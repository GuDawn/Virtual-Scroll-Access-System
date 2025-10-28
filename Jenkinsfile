pipeline {
  agent any

  stages {
    stage('Checkout') {
      steps {
        checkout scm
      }
    }

    stage('Build') {
      steps {
        // Ensure Gradle wrapper is executable and has Unix line endings, then build
        sh '''
          set -e
          chmod +x gradlew || true
          sed -i 's/\r$//' gradlew || true
          ./gradlew clean build -x test
        '''
      }
    }

    stage('Test') {
      steps {
        sh './gradlew test jacocoTestReport'
      }
      post {
        always {
          junit allowEmptyResults: true, testResults: 'build/test-results/test/*.xml'
          archiveArtifacts artifacts: 'build/reports/**', fingerprint: true
        }
      }
    }
  }

  post {
    success {
      echo '✅ Build and Test successful!'
    }
    failure {
      echo '❌ Build failed. Please check logs.'
    }
  }
}
