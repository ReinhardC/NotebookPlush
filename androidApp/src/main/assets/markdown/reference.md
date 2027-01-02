# Markdown reference

A new Markdown file starts with this page: each thing Markdown can do, written out so the source and the Markdown view can be read side by side. Keep what is useful and delete the rest. To start with an empty file instead, turn off **Markdown reference in new files** in Settings.

Select some text and the popup over it does most of this for you.

## Text

Plain text runs on as one paragraph
even when the source breaks the line.

A blank line starts a new paragraph. End a line with two spaces or a backslash\
to break it without starting one.

| Write this | To get this |
| :-- | :-- |
| `**bold**` | **bold** |
| `*italic*` | *italic* |
| `***both***` | ***both*** |
| `~~struck out~~` | ~~struck out~~ |
| `<u>underlined</u>` | <u>underlined</u> |
| `==highlighted==` | ==highlighted== |
| `` `code` `` | `code` |
| `\*not italic\*` | \*not italic\* |

## Headings

A line that starts with one to six `#` is a heading. The title of this page has one, and each section two.

### Heading 3

#### Heading 4

##### Heading 5

###### Heading 6

## Lists

- A bullet starts with `-`, `*` or `+`
- Another one
  - Indent by two spaces to nest
  - As deep as needed

1. A numbered item starts with a number and a dot
2. The next one
   1. Indent by three spaces to nest
   2. And count again

- [x] A task that is done
- [ ] A task that is open
- [ ] Tap a box in the Markdown view to tick it, or write `[x]` in place of `[ ]`

## Links

- A link with its own text: [Markdown Guide](https://www.markdownguide.org)
- An address on its own: <https://commonmark.org>
- A link named here and given further down: [CommonMark][spec]

[spec]: https://spec.commonmark.org

## Quotes

> A quote starts every line with `>`.
> It can run over several lines, and hold **other** formatting.
>
> > A quote inside a quote takes two.

> [!NOTE]
> A quote that starts with `[!NOTE]`, `[!TIP]`, `[!IMPORTANT]`, `[!WARNING]` or `[!CAUTION]` becomes a notice.

> [!WARNING]
> Like this one.

## Code

Text between backticks is `code` within a line. Three backticks on a line of their own start and end a block, which keeps its spaces and line breaks:

```json
{
  "name": "NotebookPlush",
  "tabs": 3,
  "preview": true
}
```

## Tables

Columns are set apart with `|`, and the line under the headings sets how each is aligned.

| Left | Centered | Right |
| :-- | :-: | --: |
| `:--` | `:-:` | `--:` |
| Pears | ripe | 4 |
| Plums | **very** ripe | 12 |

Pinch the Markdown view to zoom in on a table, or on anything else. Tap to zoom back out.

## Pictures

A picture is a link with `!` in front: `![what it shows](where it is)`. The text in the brackets says what the picture shows, for when it cannot be seen.

![Hills under an evening sky][picture]

Vector drawings (SVG) work the same way, and stay sharp when zoomed:

![A circle, a square and a triangle][drawing]

A picture can come from three places:

| Where | Written as |
| :-- | :-- |
| The web | `![Logo](https://example.com/logo.png)` |
| A file beside this one | `![Chart](images/chart.png)` |
| The document itself | `![Dot](data:image/png;base64,...)` |

The two pictures above are kept in the document itself, at the very end of the source, so that they show without a network or a saved file. They are named in the text and given below, as the third link under Links is. A picture pasted from the clipboard is written the same way.

## Lines

Three dashes on a line of their own draw a line across the page:

---

That is all of it. The view button in the bottom bar switches between source only, both, and Markdown view only.

[picture]: data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAPAAAAB4CAMAAAD7aI8VAAAAYFBMVEX/4pby2ZzczKHLwKW9uKizsaqpq6ygpa6Wn7GLmLOBkrV5jbdxh7hpg7pjfrtde71Yd75SdL9McMBMbJ1LapxKap1KapxKaptFa8JJbsFAaL87XqYsRHMsRHIsRHErQnDGz9FXAAAE7ElEQVR42u3b22KqOBQG4AWBQDjYmYHSmano+7/lzgkIIhhOEkP+m90WjX57hUBWLfx/soADO7ADO7ADO7BB4H9PFgd2YAf+cPB/J4sDWw/+52RxYAe2Dfz3yeLA1oP/Olkc2IFtA3+dLA5sPfhysjiwkckHX1gMzvMLPfUuGQ3/Il+Hhtz0XL7yBCPfo/H9kGSMvCLGg7+y0AMlXpCsIpsNzi4PXB6UfK0AZybnEg+5LJj+XyyM0eA8hJGgLLcQnCMYjZ/m1oGnvExsGTjNA5iMny0iQ2poshheJMiXjGssOPVegSHOLAJnwUsvm9T2gJPXBQaI0mQ+ODEyOgVmK/X8kQ0FaxWYnsWpJeA00vJCYAmYpIEe2E/IbDAxMYmvB/ZIMnfozwZDTOwAx54mGCdnAxMHfgWODQyJNb0QkrljGwmOtSscWQImupelKLakwkjzxiO2AxzFoR4YxbNLDJGZ0TuJw3j2wIaCY1/vFI5sAUeh5oy2BYwjf58CR4DNjE6Jg2jBwKaCcfTyyuQv8ZoLxvjFpPaWjWowOJy+NAULwaGxmRYHeNmoBoNpRsXeUq/h4HDkPPaXj2g4OERPiuyhFQNCMB3lodOHg30yJHsoWPNiMOe1hwn2DyX7XoP2/HXcKTBCiL0avZFPSMI+/1I8CfukDUkIvRdkePaMvYIQ2mR4GBk5jGKSMmP106R6kvZgSfEZleNws7e2T+CBGgQ4IhmVNsiypJaiZKnKvrZkB9lRerjBVxRO3eayAalVJZksKdU0Ds0IO3uGKHiexribiMiYgPiHWysxb2dKh3L6fM6mI2UEG4QV4AC31pXUp2w6aBKH5qjhwrDCWm2eTp2RKEC+bwC4eVf7hY7PljRWao4+Vg27WlV0IUp9NBqq96VU0L5E++/OO8E9NMHvxx4B7tBVkZMQnQLcrWR09Raz236wQPMVs0jZ33CcAVx1l8SC8E2g/eB2dv/S2R0Hvrc72gCwik4jtDN6NbjZKT90Br7b/aJ2+Oym6AQjT/xZlrdDYI20qr5b4M9DVLo2Wz2lvX0Cy6xSKnHXkah0bbaY3b8lRbNe1tFgvt+TVI66y9zuarrvGnk1Ry3R/H6MNfAOAst3Lai1gNV1zb651oNc+YG67tyy2nPRfCGDrdSwwMoFtfRohD2Ql7zm6moWWixkGZvfsIVaB6xgRVV1pQO2rPUSNL9Qh7JDvSNYvLcWu8w6UNcdesZ2WqjZNkv05bcHb4tV1C260Ecr6lJ0jLrfR2haecZL+821HHvbDNtHXyV61pW6YbOmaBphpPwmZuoDA56HEI4ITJW2LUW9Sxr0rNndsfktioBTecY+wvSsOYrpz9M0LcSi/wujZy0v7W7Y7uJ162b3HLNsBcuCczrDD9P9nD8cJktbvyNdocUt6rIm+KuUsuMOR5X2sdD3xYWeF3i2INdvxT4r9H5oUG4sjijtZKH3QEM7jw8r7fTSvSmajgbKPD5eqy7dW6PldgCau6jarDzegq5TK3sfMBD7BP1TLFS3O/HmrAVTtT30vdtNF7K5pNVra/sy13Y7ALX5kehaaZ0U302XsOp10pqeouy1/fSsfLBPAKu76XvbK5u6rWpbbfVgA/8p4H7r5H5TmoT9XGVL8d72ZfpjfBS4Y9f9nuEgt9EO1AeCFfjQdB1pKdoAXhYHtj1/AKj+0rHteIBUAAAAAElFTkSuQmCC
[drawing]: data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNDAgOTAiPjxyZWN0IHdpZHRoPSIyNDAiIGhlaWdodD0iOTAiIHJ4PSIxMiIgZmlsbD0iI2VhZjBmOCIvPjxjaXJjbGUgY3g9IjQ4IiBjeT0iNDUiIHI9IjI2IiBmaWxsPSIjNDE2ZGE3Ii8+PHJlY3QgeD0iOTIiIHk9IjIyIiB3aWR0aD0iNDYiIGhlaWdodD0iNDYiIHJ4PSI4IiBmaWxsPSIjZTBhOTRhIi8+PHBhdGggZD0iTTE2MCA2OCAxODYgMjIgMjEyIDY4WiIgZmlsbD0iIzVhOWE2ZSIvPjxwYXRoIGQ9Ik0yMiA4MEgyMTgiIHN0cm9rZT0iIzI5M2I1MiIgc3Ryb2tlLXdpZHRoPSIyIiBzdHJva2UtbGluZWNhcD0icm91bmQiLz48L3N2Zz4=
