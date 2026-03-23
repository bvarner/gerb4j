#!/usr/bin/env python3
import re
import sys

try:
    with open('/home/bvarner/Documents/Personal/gerb4j/test_results.txt', 'r', errors='ignore') as f:
        content = f.read()

    # Look for Maven test summary
    summary_match = re.search(r'\[INFO\]\s*(\d+)\s*tests?, (\d+) failures?, (\d+) errors?', content)
    if summary_match:
        print(f"Found test summary:")
        print(f"Tests: {summary_match.group(1)}")
        print(f"Failures: {summary_match.group(2)}")
        print(f"Errors: {summary_match.group(3)}")

    # Look for BUILD SUCCESS or FAILURE
    if 'BUILD SUCCESS' in content:
        print("\n✅ BUILD SUCCESSFUL")
    elif 'BUILD FAILURE' in content:
        print("\n❌ BUILD FAILED")

    # Get the last 30 lines
    lines = content.split('\n')
    print(f"\nLast 30 lines of output:")
    for line in lines[-30:]:
        if line.strip():
            print(line)

except Exception as e:
    print(f"Error: {e}")
    sys.exit(1)

