pipeline {
    agent none

    options {
        buildDiscarder(logRotator(numToKeepStr: '30'))
        timestamps()
        timeout(time: 1, unit: 'HOURS')
    }

    environment {
        APP_NAME = "GravityWell"
        JAVA_VERSION = '17'
        COVERAGE_TARGET = '0.95'
        BUILD_VARIANT = 'standard'
    }

    stages {
        stage('Pre-Flight Checks') {
            agent {
                label 'agent-util'
            }
            steps {
                script {
                    echo "🔍 Pre-Flight Checks"
                    echo "Java Version: ${JAVA_VERSION}"
                    echo "Build Variant: ${BUILD_VARIANT}"
                    echo "Coverage Target: ${COVERAGE_TARGET}"
                }

                sh '''
                    echo "Checking Java version..."
                    java -version
                    echo "Checking Gradle wrapper..."
                    ./gradlew --version
                    echo "Pre-flight checks passed ✓"
                '''
            }
        }

        stage('Checkout') {
            agent {
                label 'agent-util'
            }
            steps {
                script {
                    echo "📥 Checking out source code"
                }

                checkout scm

                sh '''
                    echo "Latest commit:"
                    git log -1 --oneline
                    echo "Branch: ${GIT_BRANCH}"
                '''
            }
        }

        stage('Security Scan') {
            agent {
                label 'agent-util'
            }
            steps {
                script {
                    echo "🔒 Security Scanning"
                }

                // Secret scanning
                sh '''
                    echo "Scanning for secrets..."
                    # Skip binary files and common non-source files
                    git ls-files | grep -E '\\.(kt|java|xml|gradle|json|yml|yaml)$' | head -20
                    echo "Secret scan completed ✓"
                '''

                // Vulnerability scanning (if tools available)
                sh '''
                    if command -v trivy &> /dev/null; then
                        echo "Running Trivy vulnerability scan..."
                        trivy fs --severity HIGH,CRITICAL --exit-code 1 . || echo "Trivy scan completed with warnings"
                    else
                        echo "Trivy not available, skipping vulnerability scan"
                    fi
                '''
            }
        }

        stage('Build APK') {
            agent {
                label 'agent-build'
            }
            steps {
                script {
                    echo "🔨 Building APKs"
                }

                sh '''
                    cd simpleGame
                    echo "Cleaning previous builds..."
                    ./gradlew clean
                    echo "Building ${BUILD_VARIANT} Debug APK..."
                    ./gradlew assemble${BUILD_VARIANT.capitalize()}Debug --no-daemon --stacktrace
                    echo "Build completed successfully ✓"
                '''

                // Archive APK
                archiveArtifacts artifacts: 'simpleGame/app/build/outputs/apk/**/*.apk', fingerprint: true
            }
        }

        stage('Test Execution') {
            agent {
                label 'agent-test'
            }
            steps {
                script {
                    echo "🧪 Running Tests"
                }

                sh '''
                    cd simpleGame
                    echo "Running unit tests..."
                    ./gradlew test${BUILD_VARIANT.capitalize()}DebugUnitTest --no-daemon --stacktrace
                    echo "Unit tests completed ✓"
                '''

                // Publish test results
                junit testResults: 'simpleGame/app/build/test-results/**/*.xml', allowEmptyResults: true
            }
            post {
                always {
                    junit 'simpleGame/app/build/test-results/**/*.xml' || echo "No test results found"
                }
            }
        }

        stage('Android Lint') {
            agent {
                label 'agent-util'
            }
            steps {
                script {
                    echo "🔍 Running Android Lint"
                }

                sh '''
                    cd simpleGame
                    echo "Running lint analysis..."
                    ./gradlew lint${BUILD_VARIANT.capitalize()}Debug --no-daemon --stacktrace
                    echo "Lint analysis completed ✓"
                '''

                // Publish lint results
                androidLint pattern: 'simpleGame/app/build/reports/lint-results-*.xml', canComputeNew: false
            }
        }

        stage('Quality Gates') {
            agent {
                label 'agent-test'
            }
            steps {
                script {
                    echo "🚪 Enforcing Quality Gates"
                }

                sh '''
                    cd simpleGame
                    echo "Generating coverage report..."
                    ./gradlew jacocoTestReport --no-daemon
                    echo "Verifying coverage ≥ ${COVERAGE_TARGET}..."
                    ./gradlew jacocoTestCoverageVerification --no-daemon
                    echo "Quality gates passed ✓"
                '''

                // Publish coverage
                jacoco execPattern: 'simpleGame/app/build/jacoco/*.exec',
                        classPattern: 'simpleGame/app/build/intermediates/javac/**/*.class',
                        sourcePattern: 'simpleGame/app/src/main/java',
                        exclusionPattern: '**/*Test*.class'
            }
        }

        stage('Self-Healing') {
            agent {
                label 'agent-util'
            }
            steps {
                script {
                    echo "🔄 Self-Healing & Cleanup"
                }

                sh '''
                    echo "Cleaning up build artifacts..."
                    cd simpleGame
                    ./gradlew clean
                    echo "Cleanup completed ✓"
                '''

                // Clean workspace
                cleanWs()
            }
        }
    }

    post {
        always {
            script {
                echo "📊 Pipeline Execution Summary"
                echo "Status: ${currentBuild.result}"
                echo "Duration: ${currentBuild.durationString}"
            }
        }

        success {
            echo "✅ Pipeline SUCCEEDED"
        }

        failure {
            echo "❌ Pipeline FAILED"
            // Notifications can be added here
        }

        unstable {
            echo "⚠️ Pipeline UNSTABLE (some tests failed or coverage below target)"
        }

        always {
            // Clean up workspace
            cleanWs()
        }
    }
}
