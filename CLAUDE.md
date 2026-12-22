# NotebookPlush

## The list of changes in the update dialog

`androidApp/src/main/assets/changes.txt` is what the app shows its user when it finds an update. It is part of every change that a user can notice:

- Add a line for it, `- ` first, under today's date (`YYYY-MM-DD`), with the newest date at the top and new lines at the end of their date. The dialog shows the newest first and groups them by release, which the publisher finds from the release tags. Leave out changes nobody sees, such as refactoring and CI.
- Write for someone who uses the app: short, plain, what they can do now or what no longer goes wrong. One line each, under 100 characters.
- Do not edit or reorder lines that are already on `main`: the app shows the lines its own copy does not have, so a reworded line would be shown as new.
- Before pushing to `main`, show the user the new lines and take their corrections.

`docs/whats-new.md` has the details of each feature and is kept up to date as well.
