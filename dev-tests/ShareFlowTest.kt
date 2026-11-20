import com.stone.tiktoksave.data.ShareFlow
import com.stone.tiktoksave.data.ShareMode

fun shareFlowTests() {
    Check.section("ShareMode and ShareFlow")
    Check.that(ShareMode.fromKey("A") == ShareMode.OPEN_APP && ShareMode.fromKey("B") == ShareMode.BACKGROUND && ShareMode.fromKey("ASK") == ShareMode.ASK, "stored keys A, B and ASK map to the modes")
    Check.that(ShareMode.OPEN_APP.key == "A" && ShareMode.BACKGROUND.key == "B", "keys A and B from earlier versions are unchanged (existing installs keep their choice)")
    Check.that(ShareMode.fromKey(null) == null && ShareMode.fromKey("") == null && ShareMode.fromKey("X") == null, "missing or unknown keys mean 'never chosen'")
    Check.that(ShareFlow.next(null) == ShareFlow.Step.AskAndRemember, "first share ever: ask once and remember")
    Check.that(ShareFlow.next(ShareMode.ASK) == ShareFlow.Step.AskOnly, "'ask again': ask every time")
    Check.that(ShareFlow.next(ShareMode.OPEN_APP) == ShareFlow.Step.Run(ShareMode.OPEN_APP), "default open-app: runs without asking")
    Check.that(ShareFlow.next(ShareMode.BACKGROUND) == ShareFlow.Step.Run(ShareMode.BACKGROUND), "default background: runs without asking")
    Check.that(ShareFlow.remembers(ShareFlow.Step.AskAndRemember) && !ShareFlow.remembers(ShareFlow.Step.AskOnly) && !ShareFlow.remembers(ShareFlow.Step.Run(ShareMode.OPEN_APP)), "only the very first answer is saved as the default")
    // Every mode must be reachable from the settings dropdown or the dialog.
    Check.that(ShareMode.entries.size == 3, "exactly three modes exist")
}
