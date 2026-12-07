package org.example.capstone_groupproject_csc311.service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Reads words printed in an image using the OCR engine built into Windows 10/11.
 * Runs entirely on this computer. On other systems, or if OCR fails, it returns an empty string.
 */
public class TextRecognizer {
    private static final String SCRIPT = """
            param([string]$Path)
            Add-Type -AssemblyName System.Runtime.WindowsRuntime
            [void][Windows.Media.Ocr.OcrEngine,Windows.Foundation,ContentType=WindowsRuntime]
            [void][Windows.Graphics.Imaging.BitmapDecoder,Windows.Foundation,ContentType=WindowsRuntime]
            [void][Windows.Storage.StorageFile,Windows.Foundation,ContentType=WindowsRuntime]
            $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
                $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
                $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | Select-Object -First 1
            function Wait($op, $type) {
                $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result
            }
            $file = Wait ([Windows.Storage.StorageFile]::GetFileFromPathAsync($Path)) ([Windows.Storage.StorageFile])
            $stream = Wait ($file.OpenAsync([Windows.Storage.FileAccessMode]::Read)) ([Windows.Storage.Streams.IRandomAccessStream])
            $decoder = Wait ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($stream)) ([Windows.Graphics.Imaging.BitmapDecoder])
            $bitmap = Wait ($decoder.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap])
            $engine = [Windows.Media.Ocr.OcrEngine]::TryCreateFromUserProfileLanguages()
            if ($engine) {
                $result = Wait ($engine.RecognizeAsync($bitmap)) ([Windows.Media.Ocr.OcrResult])
                [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
                Write-Output $result.Text
            }
            """;

    /** Returns the text found in the image file, or an empty string when none is found. */
    public String recognize(File imageFile) {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return "";
        }
        Path script = null;
        try {
            script = Files.createTempFile("image-describer-ocr", ".ps1");
            Files.writeString(script, "\uFEFF" + SCRIPT, StandardCharsets.UTF_8);
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-File", script.toString(), imageFile.getAbsolutePath())
                    .redirectErrorStream(false)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            byte[] output = process.getInputStream().readAllBytes();
            if (!process.waitFor(20, TimeUnit.SECONDS) || process.exitValue() != 0) {
                process.destroyForcibly();
                return "";
            }
            return clean(new String(output, StandardCharsets.UTF_8));
        } catch (java.io.IOException | RuntimeException exception) {
            return "";
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return "";
        } finally {
            if (script != null) {
                try { Files.deleteIfExists(script); } catch (java.io.IOException ignored) { }
            }
        }
    }

    static String clean(String raw) {
        String text = raw.replaceAll("\\s+", " ").strip();
        // Ignore stray marks: need at least two letters or digits to count as text.
        return text.replaceAll("[^\\p{L}\\p{N}]", "").length() >= 2 ? text : "";
    }
}
