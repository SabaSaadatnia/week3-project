# ExpenseSplit — Agent Guide (Week 3)

ExpenseSplit is a Kotlin Android app built with Jetpack Compose and Material 3. The supplied Home screen creates and opens groups. This week's work starts at `GroupScreen.kt`, where you build the member-add flow, the Add Expense form, and the Receipt view.

## Student

- GitHub: SabaSaadatnia — public fork: https://github.com/SabaSaadatnia/week3-project
- Student number: 40213014
- Submission archive: `Week3_40213014.zip`

## Scope of work

Build in `app/src/main/java/com/mse/expensesplit/ui/screens/GroupScreen.kt` (and only what it needs):

1. **Add member** — a new group starts with zero members. The user must be able to add a member. If the name is blank, show an inline error immediately and do not add.
2. **Expense form** — fields: title, amount, payer, and the set of members sharing the expense. Validation:
   - title: not blank
   - amount: positive whole number in tomans, representable as `Long`
   - payer: must be a member of the current group
   - participants: at least one member of the current group
   Show an inline error beside each invalid field and do not save until the form is valid.
3. **Receipt** — show the saved expenses, the total, and the transfers from `SettlementCalculator.calculateTransfers` (resolve member IDs to names). Handle the empty-expenses and no-debts states.
4. **Visual match** — the UI must match the Figma frames (layout, colors, spacing, text sizes). Do not improvise.

## Important files and paths

| Path | Role |
|---|---|
| `app/src/main/java/com/mse/expensesplit/ui/screens/GroupScreen.kt` | **Start here.** Member-add flow, expense form, receipt. |
| `app/src/main/java/com/mse/expensesplit/data/GroupStore.kt` | Group, member, and expense state. Use it; do not replace it. |
| `app/src/main/java/com/mse/expensesplit/data/SettlementCalculator.kt` | **Locked.** Use `calculateTransfers`; do not recompute. |
| `app/src/main/java/com/mse/expensesplit/ui/components/Buttons.kt` | **Locked.** `PrimaryButton`, `SecondaryButton`. |
| `app/src/main/java/com/mse/expensesplit/ui/components/Inputs.kt` | **Locked.** `TextInput`, `NumberInput`, `SelectInput`, `TextSelectInput`. |
| `app/src/main/java/com/mse/expensesplit/ui/theme/` | **Locked.** `Color.kt`, `Type.kt`, `Dimens.kt`, `Theme.kt`. Use tokens only. |
| `app/src/main/java/com/mse/expensesplit/ui/screens/HomeScreen.kt` | Existing Home flow. Leave it alone unless the create-group dialog blocks testing. |
| `docs/DesignMapping.md` | **Read before building.** Maps Figma component/token names to code names. |
| `SETUP.md` | Setup and troubleshooting. |

## Locked starter code

Do not edit: `data/SettlementCalculator.kt`, `ui/components/Buttons.kt`, `ui/components/Inputs.kt`, and everything under `ui/theme/`. Compose the provided APIs in the screen code.

## Figma

- Community file: https://www.figma.com/community/file/1714242173389916229
- Design file used in the guide: https://www.figma.com/design/UYhCGiVeUDWbzPwIEBvmAO/Untitled?node-id=13-3

Use the Figma MCP to inspect the frames. Before writing any UI, read `docs/DesignMapping.md` and reuse the named components and tokens instead of creating new ones. Match layout, color, spacing, and text sizes to the frames — no creative changes.

## Build, test, run

Run from the repository root:

```sh
./gradlew assembleDebug          # build debug APK
./gradlew testDebugUnitTest      # run unit tests (7 tests)
./gradlew installDebug           # install on a connected device/emulator
adb devices                      # confirm device is connected
adb shell am start -n com.mse.expensesplit/.MainActivity