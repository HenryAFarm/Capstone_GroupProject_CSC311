# Image Describer (Old version before feedback)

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
Using the H2 database.

## Running the application

Run the JavaFX application from the project root using Maven so the JavaFX runtime is configured correctly:

The ImageDescriberApplication class is mainly where you would launch the application.
Or edit the configuration to point the running at "ImageDescriberApplication"
