## [1.7.0](https://github.com/katarem/your-vitality/compare/v1.6.0...v1.7.0) (2026-12-31)

### Features

* **food:** bundle the AIY food classifier with a dish catalog ([b4a4ecb](https://github.com/katarem/your-vitality/commit/b4a4ecb1331a546e19c0906cf04f5bd9322deb8e))
* **food:** recognise dishes on the device with LiteRT ([9de8b74](https://github.com/katarem/your-vitality/commit/9de8b741153d2b8cdeaf5eaa57f28747b5ce819a))
* **food:** recognise everyday foods and search the food list ([09e6536](https://github.com/katarem/your-vitality/commit/09e653604a74c8e8c86ac031000a1c4738d4b076))
* **meal:** fill a new meal entry from a photo ([e13108c](https://github.com/katarem/your-vitality/commit/e13108c43f3dd1b911fee853488dfe4cb5613308))

### Bug Fixes

* **food:** delete camera photos on cancellation and resolve the model lazily ([592468a](https://github.com/katarem/your-vitality/commit/592468a41564e6a7d638ed40cdd4fcc44826bcc8))
* **food:** find the cola soft drink first when searching cola ([32dd20b](https://github.com/katarem/your-vitality/commit/32dd20bd54e59248fb7d550506fa547b633dafd3))
* **food:** search by common aliases and drop the kcal of a replaced food ([de83d9f](https://github.com/katarem/your-vitality/commit/de83d9f83b6ef31335809e0b921e787c7d23bcf9))
* **food:** translate descriptive dish names into Spanish ([d232d81](https://github.com/katarem/your-vitality/commit/d232d816be8eaca76a776e307b1d13a84da2cb16))

## [1.6.0](https://github.com/katarem/your-vitality/compare/v1.5.0...v1.6.0) (2026-12-14)

### Features

* **activity:** count steps and add measured activity to the calorie target ([22fbdc5](https://github.com/katarem/your-vitality/commit/22fbdc553a4e1674eb4b734f91b7d1be9f39e3cf))
* **activity:** store daily steps in database version 4 ([b2869bb](https://github.com/katarem/your-vitality/commit/b2869bbf9894bcb4a8f5164bfa3b268aadc0f9bc))

### Bug Fixes

* **activity:** credit late readings to their day and skip steps taken while blocked ([4111f82](https://github.com/katarem/your-vitality/commit/4111f82f5a4f531e8abe21aefe34f25f222c8147))

## [1.5.0](https://github.com/katarem/your-vitality/compare/v1.4.0...v1.5.0) (2026-12-14)

### Features

* **home:** mark today's workout as done and show the real streak ([e61401d](https://github.com/katarem/your-vitality/commit/e61401d225dd9f3387a0445d25f507d8cdc02b39))
* **workout:** store workout completions in database version 3 ([a88a384](https://github.com/katarem/your-vitality/commit/a88a384db4dfe264cdaef3b1d4ed3006eb7bd864))

### Bug Fixes

* **home:** fit seven training days in the week row and retry failed reads ([3b2eafc](https://github.com/katarem/your-vitality/commit/3b2eafc6de7819a0af2f61f6b739c142dd78d077))

## [1.4.0](https://github.com/katarem/your-vitality/compare/v1.3.0...v1.4.0) (2026-12-14)

### Features

* **reminder:** add reminder settings and the daily reminder rules ([00ba76c](https://github.com/katarem/your-vitality/commit/00ba76c07ac4526b1cb332aaf6e31863d28bd829))
* **reminder:** schedule workout reminders and set them from the Profile tab ([961de0b](https://github.com/katarem/your-vitality/commit/961de0b53698e1d2d7a3585c6c110b330813f7f8))

### Bug Fixes

* **reminder:** build each settings change on the latest one and keep the blocked hint ([b30b9b3](https://github.com/katarem/your-vitality/commit/b30b9b342a6acc792beca12c11cf0fcc8ed29384))
* **reminder:** keep the next alarm scheduled when delivering a reminder fails ([a892d49](https://github.com/katarem/your-vitality/commit/a892d49d464b73d8d75149569f68cdea78e9b082))
* **reminder:** resolve dependencies before starting background reminder work ([fa3f7b3](https://github.com/katarem/your-vitality/commit/fa3f7b31bb48a7ab5c72d2b898f2f15dc70d3f78))

## [1.3.0](https://github.com/katarem/your-vitality/compare/v1.2.0...v1.3.0) (2026-12-13)

### Features

* **home:** show today's calories ([428aad7](https://github.com/katarem/your-vitality/commit/428aad7db446bd10ce62ed5977db3883e152ddcc))
* **meal:** add daily meal log with calorie balance ([a3a429c](https://github.com/katarem/your-vitality/commit/a3a429c74b5a9518252f5bd10f7d2627c49e07bc))
* **meal:** add meal entry form ([8441a86](https://github.com/katarem/your-vitality/commit/8441a86e5e8fe6a513b8344ac0eeae13a3e0d8f0))
* **meal:** add meal log domain ([155a8bf](https://github.com/katarem/your-vitality/commit/155a8bf30769edc0e40ce8e340cd4ebdd649452d))
* **meal:** store meal entries in Room schema v2 ([aa00f78](https://github.com/katarem/your-vitality/commit/aa00f783c6429a1300fba63067d43d0c4f1c4144))

### Bug Fixes

* **home:** retry today's calories on resume after a read failure ([6db5f94](https://github.com/katarem/your-vitality/commit/6db5f94b1095070d91fb20e01499b493050bad85))
* **meal:** open today's day view after logging a meal from Home ([9f53cc3](https://github.com/katarem/your-vitality/commit/9f53cc37dd45ab39d5a8e4d20fcece19026e313b))
* **meal:** treat saving an entry deleted meanwhile as not found ([1214788](https://github.com/katarem/your-vitality/commit/1214788e9d596340ebe9fe5858ceea640c71ef55))

## [1.2.0](https://github.com/katarem/your-vitality/compare/v1.1.0...v1.2.0) (2026-12-13)

### Features

* **update:** check for and install app updates from GitHub Releases ([026daac](https://github.com/katarem/your-vitality/commit/026daac8ed8689d4c90243568d5f5fef5cab79c5))

## [1.1.0](https://github.com/katarem/your-vitality/compare/v1.0.0...v1.1.0) (2026-12-13)

### Features

* **home:** open the new-plan form from the empty state ([75cb7ee](https://github.com/katarem/your-vitality/commit/75cb7ee6591acd49203671fdde6b4ab9b2359131))
* **home:** show today's workout from the active plan ([bf42f5e](https://github.com/katarem/your-vitality/commit/bf42f5e821b88d10d9d6df9d6d7a39f0245ec461))
* **workout:** add Plans tab with the workout plan list ([cb083b2](https://github.com/katarem/your-vitality/commit/cb083b2723adff8b356195cad6eda2cd3ee3f5ff))
* **workout:** add workout plan domain and today's workout resolver ([1d49161](https://github.com/katarem/your-vitality/commit/1d49161fccf8628dac9eb172293312c3c9f8d0ba))
* **workout:** add workout plan editor ([b1f03eb](https://github.com/katarem/your-vitality/commit/b1f03eb69c83ee4b244dadeddbbcaf2d3bb77166))
* **workout:** open plans in a read-only view with an edit mode ([b9b8518](https://github.com/katarem/your-vitality/commit/b9b85180ec92ca07e4282df275e97ee0d7de3144))
* **workout:** provide the workout plan database through Koin ([ac2ac44](https://github.com/katarem/your-vitality/commit/ac2ac44d62d00af6d398695d2d718436e4bd2596))
* **workout:** store workout plans in Room ([7617d19](https://github.com/katarem/your-vitality/commit/7617d19004df9646f68c4e0eecaf3dc467b3965d))

### Bug Fixes

* **home:** always open an empty plan form from Home over the plan list ([4e126a7](https://github.com/katarem/your-vitality/commit/4e126a7e1de6c7ef215af80244c6bf38dff438da))
* **home:** recompute today's workout when Home is resumed ([1751386](https://github.com/katarem/your-vitality/commit/175138680fc4adbe1eba1062e44930d16ee4f518))
* **workout:** clear the storage error when an edit starts or is cancelled ([d8a1cbf](https://github.com/katarem/your-vitality/commit/d8a1cbf5ff68fd8ed2aad81cfbd1027558eb1809))
* **workout:** ignore double taps that would open two plan editors ([3feca83](https://github.com/katarem/your-vitality/commit/3feca83cd7d54afeb7dfed5c4d26b259c7e56183))
* **workout:** keep the plan list read error after a successful update ([ec6d959](https://github.com/katarem/your-vitality/commit/ec6d959b1acfbf87b6af5485866d3e9843182d9f))
* **workout:** pop only the editor route when the editor finishes ([d06671a](https://github.com/katarem/your-vitality/commit/d06671aa8702ced08faaeab41346f22ff964a0e0))
* **workout:** stop the only-plan notice flashing in the editor ([ee0cd20](https://github.com/katarem/your-vitality/commit/ee0cd20e7b5c63f000108f7fea8743b588fc97ab))

## 1.0.0 (2026-12-12)

### Features

* **profile:** compute daily calorie target from user profile ([#2](https://github.com/katarem/your-vitality/issues/2)) ([1063b90](https://github.com/katarem/your-vitality/commit/1063b90f5a27fd91b8e599439c6810a617508686))
