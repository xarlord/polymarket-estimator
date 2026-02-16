#!/bin/bash
# Test runner script for polymarket-estimator
# Run this script from the backend directory

set -e

echo "========================================"
echo "Polymarket Estimator Test Runner"
echo "========================================"
echo ""

# Check if we're in the backend directory
if [ ! -f "requirements.txt" ]; then
    echo "Error: Please run this script from the backend directory"
    echo "Usage: cd backend && bash run_tests.sh"
    exit 1
fi

echo "Checking dependencies..."

# Check if pytest is available
if ! command -v pytest &> /dev/null; then
    echo "pytest not found. Installing..."
    pip install -q pytest pytest-asyncio pytest-cov
fi

echo "Running tests..."
echo ""

# Run tests with coverage
pytest tests/ \
    -v \
    --tb=short \
    --cov=app \
    --cov-report=term-missing \
    --cov-report=html \
    --cov-report=xml \
    --cov-fail-under=80 \
    "$@"

TEST_EXIT_CODE=$?

echo ""
echo "========================================"
if [ $TEST_EXIT_CODE -eq 0 ]; then
    echo "✅ All tests passed!"
    echo ""
    echo "Coverage report:"
    echo "  HTML: htmlcov/index.html"
    echo "  XML: coverage.xml"
else
    echo "❌ Tests failed with exit code: $TEST_EXIT_CODE"
fi
echo "========================================"

exit $TEST_EXIT_CODE
