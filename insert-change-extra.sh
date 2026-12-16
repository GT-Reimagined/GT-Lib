#!/bin/sh
(
    PATTERN='Full Changelog'
    FILE1='build/gh_changelog.md'
    FILE2='CHANGELOG.md'

    #Find line number of line that matches regex pattern
    N="$(grep -n -m1 "$PATTERN" "$FILE1" | cut -f1 -d:)"

    #Print lines before matched line
    head -n"$((N-1))" "$FILE1"

    #Insert lines from other file
    cat "$FILE2"

    #Insert matched line and all lines after it
    tail -n+"$N" "$FILE1"
) > build/gh_changelog2.md
