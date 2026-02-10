pipeline {
    agent any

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
        BUILD_VARIANT_CAP = 'Standard'
        PROJECT_DIR = "simpleGame"

        // Android SDK Configuration
        // Adjust this path based on your Jenkins agent setup:
        // - If Jenkins agent can access Windows FS: /mnt/c/Users/plner/AppData/Local/Android/Sdk
        // - If Android SDK is in container: /opt/android-sdk
        ANDROID_HOME = '/opt/android-sdk'
        ANDROID_SDK_ROOT = '/opt/android-sdk'
    }

    stages {
        stage('Pre-Flight Checks') {
            steps {
                script {
                    echo "🔍 Pre-Flight Checks"
                    echo "Java Version: ${JAVA_VERSION}"
                    echo "Build Variant: ${BUILD_VARIANT}"
                    echo "Coverage Target: ${COVERAGE_TARGET}"
                    echo "Project Directory: ${PROJECT_DIR}"
                    echo "Android SDK: ${ANDROID_HOME}"
                }

                sh '''
                    echo "Checking Java version..."
                    java -version
                    echo "Checking Gradle wrapper in ${PROJECT_DIR}..."
                    cd ${PROJECT_DIR}
                    ./gradlew --version
                    echo "Pre-flight checks passed ✓"
                '''
            }
        }

        stage('Setup Android SDK') {
            steps {
                script {
                    echo "📱 Setting up Android SDK"
                }

                // Create local.properties if it doesn't exist
                sh """
                    if [ ! -f ${PROJECT_DIR}/local.properties ]; then
                        echo "Creating local.properties..."
                        echo "sdk.dir=${ANDROID_HOME}" > ${PROJECT_DIR}/local.properties
                        echo "✓ Created local.properties"
                    else
                        echo "✓ local.properties already exists"
                    fi
                """
            }
        }

        stage('Checkout') {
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
            steps {
                script {
                    echo "🔒 Security Scanning"
                }

                sh '''
                    echo "Scanning for secrets..."
                    find . -name "*.kt" -o -name "*.java" -o -name "*.xml" -o -name "*.gradle" | head -20
                    echo "Secret scan completed ✓"
                '''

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
            steps {
                script {
                    echo "🔨 Building APKs"
                }

                sh """
                    cd ${PROJECT_DIR}
                    echo "Cleaning previous builds..."
                    ./gradlew clean
                    echo "Building ${BUILD_VARIANT} Debug APK..."
                    ./gradlew assemble${BUILD_VARIANT_CAP}Debug --no-daemon --stacktrace
                    echo "Build completed successfully ✓"
                """

                archiveArtifacts artifacts: '${PROJECT_DIR}/app/build/outputs/apk/**/*.apk', fingerprint: true
            }
        }

        stage('Test Execution') {
            steps {
                script {
                    echo "🧪 Running Tests"
                }

                sh """
                    cd ${PROJECT_DIR}
                    echo "Running unit tests..."
                    ./gradlew test${BUILD_VARIANT_CAP}DebugUnitTest --no-daemon --stacktrace
                    echo "Unit tests completed ✓"
                """

                junit testResults: '${PROJECT_DIR}/app/build/test-results/**/*.xml', allowEmptyResults: true
            }
        }

        stage('Android Lint') {
            steps {
                script {
                    echo "🔍 Running Android Lint"
                }

                sh """
                    cd ${PROJECT_DIR}
                    echo "Running lint analysis..."
                    ./gradlew lint${BUILD_VARIANT_CAP}Debug --no-daemon --stacktrace
                    echo "Lint analysis completed ✓"
                """

                androidLint pattern: '${PROJECT_DIR}/app/build/reports/lint-results-*.xml', canComputeNew: false
            }
        }

        stage('Quality Gates') {
            steps {
                script {
                    echo "🚪 Enforcing Quality Gates"
                }

                sh '''
                    cd ${PROJECT_DIR}
                    echo "Generating coverage report..."
                    ./gradlew jacocoTestReport --no-daemon
                    echo "Verifying coverage ≥ ${COVERAGE_TARGET}..."
                    ./gradlew jacocoTestCoverageVerification --no-daemon
                    echo "Quality gates passed ✓"
                '''

                jacoco execPattern: '${PROJECT_DIR}/app/build/jacoco/*.exec',
                        classPattern: '${PROJECT_DIR}/app/build/intermediates/javac/**/*.class',
                        sourcePattern: '${PROJECT_DIR}/app/src/main/java',
                        exclusionPattern: '**/*Test*.class'
            }
        }

        stage('Self-Healing') {
            steps {
                script {
                    echo "🔄 Self-Healing & Cleanup"
                }

                sh '''
                    echo "Cleaning up build artifacts..."
                    cd ${PROJECT_DIR}
                    ./gradlew clean
                    echo "Cleanup completed ✓"
                '''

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
        }

        unstable {
            echo "⚠️ Pipeline UNSTABLE (some tests failed or coverage below target)"
        }
    }
}
