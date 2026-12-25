// CI simple avec le Dockerfile du projet : build -> tests -> image.
// Si une étape échoue, les suivantes ne sont pas lancées.
pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
    }

    environment {
        BUILD_IMAGE = "affiliatelink-build:${BUILD_NUMBER}"
        TEST_CONTAINER = "affiliatelink-test-${BUILD_NUMBER}"
        APP_IMAGE = "wassimrf/affiliatelink:${BUILD_NUMBER}"
    }

    stages {
        stage('Build') {
            steps {
                // étape "build" du Dockerfile : Maven + JDK 17 + le code
                sh 'docker build --target build -t "$BUILD_IMAGE" .'
            }
        }

        stage('Tests') {
            steps {
                // AffiliatelinkApplicationTests exige une base PostgreSQL : exclu de la CI.
                // Les tests *IT ne sont pas lancés : le conteneur de test n'a pas accès à Docker.
                sh '''
                    rm -rf surefire-reports
                    docker rm -f "$TEST_CONTAINER" 2>/dev/null || true
                    docker run --name "$TEST_CONTAINER" "$BUILD_IMAGE" \
                        mvn -B verify '-Dtest=*Test,*Tests,!AffiliatelinkApplicationTests'
                '''
            }
            post {
                always {
                    // docker cp : récupère les rapports sans partager de dossier avec le conteneur
                    sh 'docker cp "$TEST_CONTAINER":/build/target/surefire-reports . || true'
                    sh 'docker rm -f "$TEST_CONTAINER" || true'
                    junit testResults: 'surefire-reports/*.xml', allowEmptyResults: true
                }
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
