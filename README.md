# Image Describer

Purpose: To describe any image into text, giving you a description of said image. Allowing for some to read or hear, how this is described in text.

## Teammates who contributed
Henry Arevalo, Sheraz Rahim, Patrick Hickey, Michael Hickey, Paul Quigley, and Muhammad Faseeh



## Disclosure

This is image classification, not a full image-captioning or object-detection model. Its subject suggestions can still be wrong, and it may omit a subject when confidence is low.

## Function
The application describes an image's overall colors, lighting, orientation, and major color regions. It also uses a free MobileNetV2 image-classification model to suggest a likely subject only when the model is sufficiently confident. This is intentionally a cautious visual guess, not something that can be able to correctly confirmed that object.



## Required
The model runs on your computer and does not call Google Cloud Vision or another paid service. The image itself is never uploaded. The first analysis needs an internet connection to download the quantized model (about 3.7 MB) and its class labels. Both are cached under `~/.image-describer/models/`; later analyses run locally without internet. The model file is checked against its SHA-256 digest before use.

Model: [MobileNetV2 ImageNet](https://huggingface.co/onnx-community/mobilenet_v2_1.0_224), quantized ONNX weights. It was pretrained for ImageNet classification and converted for ONNX Runtime. No API key, account, or usage charges are needed.


## JavaFx, and Springboot

Uses Java Version 25, Springboot 4.1.1, and maven 3
Database: embedded Apache Derby. It needs no install or setup: Maven downloads it when you build, and the app creates its files in a `data` folder on first run. Each computer starts with its own empty database, and accounts and saved descriptions are stored there. The H2 database and its web console have been removed.

To use Azure SQL Database instead, set these environment variables before starting the app:

- `AZURE_SQL_URL`, for example `jdbc:sqlserver://<server>.database.windows.net:1433;database=<db>;encrypt=true;trustServerCertificate=false;loginTimeout=30;`
- `AZURE_SQL_USERNAME`
- `AZURE_SQL_PASSWORD`
- `DB_DIALECT=org.hibernate.dialect.SQLServerDialect`

Reading text in images is done by the same Florence-2 model (see below), so it works on Windows, macOS and Linux.

## Image recognition (Florence-2)

The app describes pictures with Microsoft's Florence-2-base model (MIT licence), run locally through ONNX Runtime.
No picture leaves the computer and no account or key is needed.

- The first time you pick an image the app downloads about 275 MB of model files into
  `~/.image-describer/models/florence-2-base/` and checks each file against a SHA-256 hash. The status line shows progress.
- If the download or model fails (offline, low memory), the app falls back to the colour description and the small
  MobileNet classifier, so a description always appears.
- The code is in `service/florence/`: `FlorenceModelFiles` (download), `FlorenceImagePreprocessor` (768 x 768 input),
  `BpeTokenizer`, `FlorenceGenerator` (the four models and the word-by-word loop) and `FlorenceImageDescriber` (what the screen calls).
- `FlorenceGeneratorIntegrationTest` runs the real model and skips itself when the files are not on the computer.

## Running the application

Run the JavaFX application from the project root using Maven so the JavaFX runtime is configured correctly:

The ImageDescriberApplication class is mainly where you would launch the application.
Or edit the configuration to point the running at "ImageDescriberApplication"
