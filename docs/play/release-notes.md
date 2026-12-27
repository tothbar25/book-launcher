# Release notes v221 (0.221.0)

## en-GB / en-US
• A diagnostics-only build.
Nothing about how the
launcher behaves changes.
• Search's top result row
sometimes does not react to
a tap, in any scenario —
while every row below it
works. Diagnostics have
proved the tap never reaches
the search panel; this build
adds one witness line at the
moment a finger lands, on
both screens that can host
search, so the exact stretch
where the tap is lost can be
named from the log.
• The top-row fault itself is
not fixed in this build and
is not claimed to be: the
fix ships when the cause is
proven, not before.
• No new permissions.
