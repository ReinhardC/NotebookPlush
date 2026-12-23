# Backlog

Ideas that are wanted but not built yet.

## Copy path, for JSON

Tells where the caret is in a JSON file, as a path such as `users[3].address.city`, and copies it. With as little on the screen as possible:

- One item in the **⋮** menu of a `.json` tab, **Copy path**, beside Format JSON. The path stands at its right in gray, as the encoding does at **Text encoding**. A click copies it. Nothing new in the bars or the editor.
- A keyboard shortcut that copies it without the menu, such as Ctrl+Shift+C if that is free. This is for DeX most of all.
- Only the text before the caret is read, and the name the caret is in, so a mistake further down does not matter.
- It is worked out when the menu opens, not while typing, so that big files stay fast.
- The menu shortens a long path at its front, so that the end stays readable. The copy is always the whole path.
- A name with a space or a dot in it is written as `["first name"]`.
