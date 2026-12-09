package org.example.capstone_groupproject_csc311.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drives the running server the way the React app does: cookies, CSRF header and JSON. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        // Own schema in the Docker PostgreSQL database (docker compose up -d); dropped when the test ends,
        // so the real tables are never touched.
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.default_schema=apitest",
        "spring.datasource.hikari.connection-init-sql=CREATE SCHEMA IF NOT EXISTS apitest",
        "spring.jpa.show-sql=false",
        "app.florence.enabled=false"
})
class ApiTest {
    // Throwaway values for the in-memory test database only.
    private static final String USERNAME = "test-reader";
    private static final String SECOND_USERNAME = "test-reader-two";
    private static final String PASSWORD = "Test-Password-1!";
    private static final String EMAIL = "reader@example.com";
    private static final String IMAGE_HASH = "a".repeat(64);

    @Value("${local.server.port}")
    private int port;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

    @Test
    void accountAndHistoryWorkFromStartToFinish() throws Exception {
        assertEquals(401, get("/api/account/me").statusCode());

        String account = "{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD
                + "\",\"email\":\"" + EMAIL + "\"}";
        assertEquals(403, send(request("/api/auth/register")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(account))).statusCode(), "CSRF token is required");

        assertEquals(400, postJson("/api/auth/register",
                "{\"username\":\"someone\",\"password\":\"weak\",\"email\":\"a@b.co\"}").statusCode());
        assertEquals(400, postJson("/api/auth/register",
                "{\"username\":\"someone\",\"password\":\"A!" + "a".repeat(80) + "\",\"email\":\"a@b.co\"}").statusCode());
        assertEquals(400, postJson("/api/auth/register",
                "{\"username\":\"someone\",\"password\":\"" + PASSWORD + "\",\"email\":\"nope\"}").statusCode());
        assertEquals(201, postJson("/api/auth/register", account).statusCode());
        assertEquals(409, postJson("/api/auth/register", account).statusCode());

        assertEquals(401, signIn("wrong-Password-1!").statusCode());
        assertEquals(204, signIn(PASSWORD).statusCode());
        assertTrue(get("/api/account/me").body().contains(USERNAME));

        String description = "{\"fileName\":\"cat.png\",\"description\":\"A cat on a chair.\","
                + "\"imageHash\":\"" + IMAGE_HASH + "\"}";
        HttpResponse<String> saved = postJson("/api/descriptions", description);
        assertEquals(201, saved.statusCode());
        HttpResponse<String> duplicate = postJson("/api/descriptions", description);
        assertEquals(409, duplicate.statusCode());
        assertTrue(duplicate.body().contains("already in your history"));
        assertTrue(get("/api/descriptions").body().contains("A cat on a chair."));

        String id = saved.body().replaceAll(".*\"id\":(\\d+).*", "$1");
        assertEquals(204, send(request("/api/descriptions/" + id)
                .header("X-XSRF-TOKEN", token())
                .DELETE()).statusCode());
        assertEquals("[]", get("/api/descriptions").body());

        assertEquals(204, send(request("/api/auth/logout")
                .header("X-XSRF-TOKEN", token())
                .POST(HttpRequest.BodyPublishers.noBody())).statusCode());
        assertEquals(401, get("/api/descriptions").statusCode());

        String secondAccount = "{\"username\":\"" + SECOND_USERNAME + "\",\"password\":\"" + PASSWORD
                + "\",\"email\":\"second@example.com\"}";
        assertEquals(201, postJson("/api/auth/register", secondAccount).statusCode());
        assertEquals(204, signIn(PASSWORD, SECOND_USERNAME).statusCode());
        assertEquals(201, postJson("/api/descriptions", description).statusCode(),
                "The same image can be saved by a different user.");
    }

    @Test
    void forgottenUsernameAndPasswordCanBeRecovered() throws Exception {
        get("/api/account/me");   // picks up the CSRF cookie
        String newPassword = "Fresh-Password-2!";
        assertEquals(201, postJson("/api/auth/register", "{\"username\":\"recover-me\",\"password\":\""
                + PASSWORD + "\",\"email\":\"Recover@Example.com\"}").statusCode());

        // No mail server is configured in tests, so recovery checks the username and email directly.
        assertTrue(get("/api/auth/recovery").body().contains("false"));
        HttpResponse<String> found = postJson("/api/auth/forgot-username", "{\"email\":\"recover@example.com\"}");
        assertEquals(200, found.statusCode());
        assertTrue(found.body().contains("recover-me"));
        assertEquals(404, postJson("/api/auth/forgot-username", "{\"email\":\"nobody@example.com\"}").statusCode());

        String wrongEmail = "{\"username\":\"recover-me\",\"email\":\"nobody@example.com\",\"password\":\"" + newPassword + "\"}";
        assertEquals(404, postJson("/api/auth/forgot-password", wrongEmail).statusCode());
        assertEquals(400, postJson("/api/auth/forgot-password",
                "{\"username\":\"recover-me\",\"email\":\"recover@example.com\",\"password\":\"weak\"}").statusCode());
        assertEquals(200, postJson("/api/auth/forgot-password",
                "{\"username\":\"recover-me\",\"email\":\"recover@example.com\",\"password\":\"" + newPassword + "\"}").statusCode());

        assertEquals(401, signIn(PASSWORD, "recover-me").statusCode());
        assertEquals(204, signIn(newPassword, "recover-me").statusCode());

        // A reset link that was never issued is refused.
        assertEquals(404, get("/api/auth/reset-password?token=not-a-real-token").statusCode());
        assertEquals(410, postJson("/api/auth/reset-password",
                "{\"token\":\"not-a-real-token\",\"password\":\"" + newPassword + "\"}").statusCode());
    }

    @Test
    void anyoneCanDescribeAPicture() throws Exception {
        get("/api/account/me");   // picks up the CSRF cookie
        BufferedImage red = new BufferedImage(120, 80, BufferedImage.TYPE_INT_RGB);
        int[] pixels = new int[120 * 80];
        Arrays.fill(pixels, 0xCC1111);
        red.setRGB(0, 0, 120, 80, pixels, 0, 120);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(red, "png", png);

        HttpResponse<String> response = upload("red.png", png.toByteArray());
        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("dominated by red"), response.body());
        assertTrue(response.body().contains("landscape-oriented"), response.body());
        assertTrue(response.body().matches("(?s).*\"imageHash\":\"[0-9a-f]{64}\".*"), response.body());

        assertEquals(400, upload("notes.txt", "not a picture".getBytes(StandardCharsets.UTF_8)).statusCode());
    }

    private HttpResponse<String> upload(String fileName, byte[] content) throws IOException, InterruptedException {
        String boundary = "test-boundary";
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"image\"; filename=\"" + fileName
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(content);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return send(request("/api/analyze")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("X-XSRF-TOKEN", token())
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())));
    }

    private HttpResponse<String> signIn(String password) throws IOException, InterruptedException {
        return signIn(password, USERNAME);
    }

    private HttpResponse<String> signIn(String password, String username) throws IOException, InterruptedException {
        return send(request("/api/auth/login")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-XSRF-TOKEN", token())
                .POST(HttpRequest.BodyPublishers.ofString(
                        "username=" + username + "&password=" + password.replace("!", "%21"))));
    }

    private HttpResponse<String> postJson(String path, String json) throws IOException, InterruptedException {
        return send(request(path)
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", token())
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return send(request(path).GET());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String token() {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
                .map(HttpCookie::getValue)
                .findFirst()
                .orElseThrow(() -> new AssertionError("The server did not send an XSRF-TOKEN cookie"));
    }
}
