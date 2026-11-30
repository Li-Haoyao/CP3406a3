# Device review checklist — not yet an executed record

Fill this table using a real emulator or device. Keep actual screenshots separately and record their names. Do not prefill unexecuted rows as passes.


| Check | Steps and expected result | Actual result / evidence |
| --- | --- | --- |
| First launch offline | Disable network before launch. Six lessons and practice still work, with zero initial statistics. | Not run |
| Answer and result | Submit one correct and one incorrect answer. Feedback explains each result; final score and statistics agree with submitted answers. | Not run |
| No double count | Tap Check answer quickly twice. One answer is stored; selection becomes disabled after submission. | Not run |
| Resume and rotation | Leave a session after an answer. Return via Home; rotate the device. Stored answer and current question remain consistent. | Not run |
| Process restart | Start/answer/advance; force-stop the app in system settings, then relaunch. Home resumes the same session at the saved position. | Not run |
| Latest mistakes | Finish with a wrong answer; open review; answer correctly and finish. This question no longer appears in the unresolved mistake count. | Not run |
| Early ending | Answer one item, end the session early. That answer counts; unanswered items do not reduce accuracy; completed-session count does not increase. | Not run |
| Download | Read a lesson and explicitly load its challenge. Original English content, source, licence and fetch time are shown. Capture online evidence. | Not run |
| Offline cache | After a successful download, disable internet and reopen the lesson. Saved content remains readable; failed refresh retains it and shows an error. | Not run |
| Failed initial request | Clear downloaded challenges; disable internet; request a challenge. Show an understandable error while built-in learning stays usable. | Not run |
| Settings persistence | Change language, theme, difficulty and question count; force-stop/relaunch. All preferences are restored; active sessions keep their original questions. | Not run |
| Data deletion | Cancel history deletion first; records remain. Confirm deletion; answers/sessions/read markers clear, while curriculum, cache and preferences remain. Clear cache separately. | Not run |
| English/Chinese | Inspect all four core screens, one lesson, question, explanation, error and confirmation in both languages. Online source wording remains English. | Not run |
| Large text | Increase Android font size to about 200%; inspect navigation, settings, choices and feedback. Text/actions stay readable and reachable by scrolling. | Not run |
| TalkBack | Use TalkBack to navigate tabs, read question/code, select an option and submit. Selection state and textual feedback are understandable. Record problems rather than assuming a pass. | Not run |
| Layout and theme | Test portrait/landscape, a narrow phone and tablet-width device, light and dark themes. Check contrast, code scrolling, keyboard and system-bar insets. | Not run |
| Permissions and traffic | Confirm no dangerous-permission prompts. Core launch/practice sends no app-initiated network request; challenge request occurs only on explicit download. | Not run |

For submission, use Android Studio's **File → Export → Export to zip file** after local review. Keep the final GitHub source in sync with the exported version.
