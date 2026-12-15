pipeline {
    agent any

    stages {
        stage('Build APK') {
            steps {
                bat 'gradlew.bat clean assembleDebug'
            }
        }

        stage('Unit Tests') {
            steps {
                bat 'gradlew.bat testDebugUnitTest'
            }
        }

        stage('Archive APK') {
            steps {
                archiveArtifacts artifacts: 'app/build/outputs/apk/debug/*.apk',
                                 fingerprint: true
            }
        }
    }
}