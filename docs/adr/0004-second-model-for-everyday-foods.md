# ADR 0004: A second on-device model for everyday foods, and a searchable food list

- Status: accepted
- Date: 2026-12-31

## Context

The AIY food model (ADR 0003) only names prepared dishes. It has no class for coffee, any other drink, fruit or a plain
pizza, so a photo of a coffee with milk was always answered with wrong dishes ("Panna cotta", "Rice pudding"). When the
suggestions were wrong there was no way to reach the right food other than typing its name and calories.

## Requirements

- Recognise a coffee and other common foods the dish model lacks, offline and without new permissions or dependencies.
- Keep suggesting every dish that was suggested before.
- An open licence that allows shipping the model inside the APK, and a small one: the APK already carries 21 MB of model.
- Let the user find any known food by name, in the app language, when recognition is wrong.

## Options considered

### Option 1: Only add everyday foods to the search

- Pros: no size cost.
- Cons: a photo of a coffee is still answered with wrong dishes.

### Option 2: EfficientNet-Lite0, int8 (ImageNet, 5.4 MB)

- Pros: smallest; runs on the LiteRT interpreter the app already has.
- Cons: weaker than Lite2 on the harder coffee photos.

### Option 3: EfficientNet-Lite2, int8 (ImageNet, 7.2 MB)

- Pros: same runtime; Apache-2.0 (stated in the model's metadata); its 1000 classes include espresso, cup, coffee mug,
  red wine, beer glass, pizza, ice cream, banana, orange, strawberry and other foods.
- Cons: 7.2 MB more; ImageNet is a general set, so it knows few foods and cannot tell a coffee with milk from a cortado.

## Decision

Option 3, next to the AIY model. The model (`efficientnet_lite2_int8.tflite`, from
`https://storage.googleapis.com/mediapipe-models/image_classifier/efficientnet_lite2/int8/1/efficientnet_lite2.tflite`,
SHA-256 `7fc3a7dbc1cd2833b162a54577afb47ab531d9c4b799ef11d90a4c56fe4ed5ad`) is a Compose resource file like the first
one. Both models see the same centered square of the photo, and up to three recognitions of each are offered, sorted
by confidence, so neither can push out what the other recognised. Foods the model cannot tell apart count as one.

`files/food/everyday_foods.tsv` lists 224 everyday foods and drinks missing from `dishes.tsv`, with approximate kcal per
serving and English and Spanish names. Some are linked to model classes; the probabilities of all the classes of a food
are added up. The classes "espresso", "cup", "coffee mug" and "eggnog" (what a milky coffee is often taken for) together
mean a coffee, and offer coffee with milk, black coffee and cortado for the user to pick.

Every food of both files can be searched from the form of a new entry, by name in the app language, ignoring case and
accents. The names of everyday foods may carry aliases that are only used to search ("croissant" for "Cruasán").

The minimum confidence is 15%. Measured with Python LiteRT and the app's preprocessing on 16 photos of coffees from
Wikimedia Commons and 305 photos of 61 dishes from Food-101: 15 of the 16 coffees reach it, and 5 of the 305 dishes are
wrongly offered a coffee (9 at 10%). The model expects channels from -1 to 1, so pixels are quantized with the scale and
zero point of its input tensor; feeding it raw pixels recognised fewer foods.

## Consequences

- Positive: a coffee and other common foods are recognised from a photo; a wrong recognition is a search away from the
  right food; no new dependency or permission.
- Negative: the APK grows by about 7 MB; recognition runs two models one after the other; a cup of tea is offered as a
  coffee; the kcal values are estimates written for this app, as in ADR 0003.
- Follow-up: the Pro mode (on-device VLM) may tell drinks apart and estimate portions.
