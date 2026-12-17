#!/bin/sh
FILE1='build/gh_changelog.md'
FILE2='CHANGELOG.md'
cp $FILE1 build/gh_changelog2.md
N="$(grep -c '' $FILE1)"
INSERT_POINT=$((N - 1))
sed "${INSERT_POINT}r ${FILE2}" build/gh_changelog2.md
