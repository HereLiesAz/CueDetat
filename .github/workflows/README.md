# Repository automation

<!-- central-workflow-outcomes:begin -->
## Workflow outcomes

Latest completed execution across refs. Append `&view=json` to a badge URL for the exact executor, run/attempt and links; `&view=run` opens the archive when available, otherwise native Actions.
Central outcomes and logs live on this repository's `workflow-outcomes` branch: `runs/<run-id>/<attempt>/` (primary) or `runs/1504479950/<run-id>/<attempt>/` (secondary). Local CI logs stay in native Actions.
After cloning a starter, verify the badge URL uses the new repository ID and confirm it in JSON when an outcome exists; sync refreshes inherited badge IDs. [Live progress and log delivery](https://github.com/HereLiesAz/workflows/blob/main/docs/WORKFLOW_OUTCOMES.md#live-progress-subscriptions) are relayed by the Worker without a reporting Actions run.
Central hand-off tracker runs do not count as execution. Reusable workflows are reported by their callers.
A grey unknown badge means no recorded outcome. No logs are stored in this README.

| Workflow | Execution | Outcome |
| --- | --- | --- |
| Android CI | Local | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid-ci.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid-ci.yml&view=run) |
| CueDetat Android GitHub Release | Central | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid-github-release.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid-github-release.yml&view=run) |
| Merged Build &amp; Release | Local | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid_debug_apk_release.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid_debug_apk_release.yml&view=run) |
| Android Release Build | Local | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid_release.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fandroid_release.yml&view=run) |
| Deploy Capture Relay | Central | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fcapture-relay-deploy.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fcapture-relay-deploy.yml&view=run) |
| Deploy Jekyll with GitHub Pages dependencies preinstalled | Local | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fjekyll-gh-pages.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fjekyll-gh-pages.yml&view=run) |
| Labeler | Local | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Flabel.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Flabel.yml&view=run) |
| Play Publish (AAB) | Central | [![Latest outcome](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fplay_publish.yml)](https://workflows.hereliesaz.workers.dev/outcome/988574413?workflow=.github%2Fworkflows%2Fplay_publish.yml&view=run) |

<!-- central-workflow-outcomes:end -->
