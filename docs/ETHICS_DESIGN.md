# Ethical design and implementation evidence

This document connects the Assessment 2 themes of privacy/location and accessibility/inclusion to the education app. It records implementation decisions, rather than claiming that a legal or accessibility audit has been completed.

| Decision | Implementation evidence | Reason and trade-off |
| --- | --- | --- |
| Collect no location, sensor or identity data | Manifest requests only `INTERNET`; no accounts or analytics | A quiz does not need these data. No social leaderboard or cross-device profile is provided. |
| Keep learning records local | Room tables in the private app database; Preferences DataStore; `allowBackup=false` plus explicit cloud/device-transfer exclusions for Android 12+ and legacy backup rules | Reduces data disclosure and profiling. Device loss/uninstall removes progress. Rooted or compromised devices are outside this protection. |
| Make connectivity voluntary | `LessonScreen` explains requests; `refreshChallenge` is called on the learner's button action | Core content is available offline; no background refresh or WorkManager is needed for this CP3406 design. GitHub still sees connection metadata. |
| Separate data controls | Confirmed history deletion versus cached-content deletion | A learner can reset outcomes while retaining useful study material. There is no account-wide cloud deletion to perform. |
| Preserve learner autonomy | No timer, streak, advertisements, push notification or public ranking | Less pressure and fewer interruptions. No claim is made that removing timers benefits every learning task. |
| Provide accessible interactions | Semantic headings, selectable radio rows, textual feedback, flexible height, scrollable content and code blocks | Larger text and assistive technology can use the same flow; physical-device TalkBack and font-scale review remain necessary. |
| Include bilingual built-in material | English and Chinese prompts, options, explanations and lessons; persistent language preference | Supports two language groups. Remote exercise text stays English to preserve source wording; it is not falsely presented as translated. |
| Avoid misleading achievement claims | Accuracy counts submitted attempts; lesson-read markers are separate; history labels unfinished/ended sessions | Statistics describe app activity, not independent proof of competence or learning gains. |
| Credit external content | Source link, fetch time and MIT notice for Exercism; full licence in assets/Settings | Learners can inspect provenance. Remote content may change, disappear or be unavailable on a network. |

Relevant ACS ideas include public interest (reduce foreseeable privacy and exclusion harms), honesty (accurate attribution and limits), and competence (appropriate architecture, testing and review). Use the exact ACS sources and terminology from the student's final Assessment 2 presentation when writing the personal reflection.

Testing can demonstrate observable properties, such as retaining an answer after reopening a database. It cannot demonstrate that every user finds the app accessible or that the app improves grades. A future evaluation should include consenting representative learners, an accessible task protocol and minimal collection of study data.
