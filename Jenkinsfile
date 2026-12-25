pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
    }

    environment {
        BUILD_IMAGE = "affiliatelink-build:latest"
        APP_IMAGE = "wassimrf/affiliatelink:latest"
    }

    stages {
        stage('Build') {
            steps {
                sh 'docker build --target build -t "$BUILD_IMAGE" .'
            }
        }

        stage('Tests') {
            steps {
                sh '''docker run --rm "$BUILD_IMAGE" mvn -B verify '-Dtest=*Test,*Tests,!AffiliatelinkApplicationTests' '''
            }
        }

        stage('Image') {
            steps {
                sh 'docker build -t "$APP_IMAGE" .'
            }
        }
    }

    post {
        always {
            sh 'docker rmi "$BUILD_IMAGE" || true'
        }
    }
}
