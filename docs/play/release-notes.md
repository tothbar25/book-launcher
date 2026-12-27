# Release notes v220 (0.220.0)

## en-GB / en-US
• Search presses are now held
by your finger itself: while a
prediction row is pressed, new
results wait — the hold is set
by the touch itself, not by a
background observer, so a list
can never change under a press
that has already begun.
• A just-opened search panel
now opens with its settled
list: the first results are
the real ones, and nothing
replaces them in the first
moments while you reach for
a row.
• The prediction list never
shows a half-cut row as
tappable any more: rows are
shown whole or not at all,
and the last row can always
be scrolled clear of the
panel's fade.
• Behind the scenes, the saved
app list Boo(k) reopens from
is now written so it cannot
be lost in an app's final
seconds, and search presses
(including in the app grid)
leave clearer diagnostics
lines, so a tap that ever
goes missing can be traced
from the log.
• No new permissions.
