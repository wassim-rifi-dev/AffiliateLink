
pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 40, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        JAVA_HOME = '/opt/java/openjdk'
        PATH = "${JAVA_HOME}/bin:${PATH}"
        TESTCONTAINERS_HOST_OVERRIDE = 'host.docker.internal'
    }

    stages {
        stage('Verify Environment') {
            steps {
                sh '''
                    java -version
                    javac -version
                    echo "$JAVA_HOME"
                '''
            }
        }

        stage('Tests') {
            steps {
                sh './mvnw -B clean verify "-Dtest=*Test,*Tests"'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/*.xml',
                        allowEmptyResults: true

                    script {
                        if (fileExists('target/site/jacoco/jacoco.xml')) {
                            recordCoverage(
                                tools: [[
                                    parser: 'JACOCO',
                                    pattern: 'target/site/jacoco/jacoco.xml'
                                ]]
                            )
                        }
                    }
                }
            }
        }

        // احتفظ بمرحلتي Build image وPush image
        // الموجودتين في Jenkinsfile الحالي.
    }
}
