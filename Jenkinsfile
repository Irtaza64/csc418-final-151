pipeline {
    agent any

    triggers {
        pollSCM('H/2 * * * *')
    }

    options {
        timeout(time: 30, unit: 'MINUTES')
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        IMAGE_NAME     = 'shopcalc-151'
        CONTAINER_NAME = 'shopcalc-151'
        HOST_PORT      = '8151'
        CONTAINER_PORT = '8080'
        REG_NO         = 'SP23-BSE-151'
        IMAGE_TAG      = "${env.BUILD_NUMBER}"
        DOCKER_BUILDKIT = '1'
        MAVEN_OPTS     = '-Xmx384m'
    }

    stages {
        stage('Build') {
            steps {
                echo "Building ShopCalc for ${REG_NO} (build #${BUILD_NUMBER})"
                sh 'mvn -B -DskipTests compile'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn -B test'
            }
            post {
                always {
                    junit allowEmptyResults: false, testResults: 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B -DskipTests package'
                archiveArtifacts artifacts: 'target/shopcalc.jar', fingerprint: true
            }
        }

        stage('Docker Build') {
            steps {
                sh "docker build -t ${IMAGE_NAME}:${IMAGE_TAG} -t ${IMAGE_NAME}:latest ."
            }
        }

        stage('Approve') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    input message: "Approve deployment of ${IMAGE_NAME}:${IMAGE_TAG} to port ${HOST_PORT}?",
                          ok: 'Approve & Deploy'
                }
            }
        }

        stage('Deploy') {
            steps {
                sh """
                    docker rm -f ${CONTAINER_NAME} || true
                    docker run -d \
                        --name ${CONTAINER_NAME} \
                        --restart unless-stopped \
                        -e REG_NO=${REG_NO} \
                        -p ${HOST_PORT}:${CONTAINER_PORT} \
                        ${IMAGE_NAME}:${IMAGE_TAG}
                """
            }
        }

        stage('Smoke Test') {
            steps {
                sh '''
                    set -e
                    BASE_URL="http://localhost:${HOST_PORT}"

                    echo "Waiting for ${BASE_URL}/health ..."
                    READY=0
                    for i in $(seq 1 15); do
                        if curl -sf "${BASE_URL}/health" | grep -q "^OK$"; then
                            READY=1
                            break
                        fi
                        sleep 1
                    done

                    if [ "${READY}" -ne 1 ]; then
                        echo "FAIL: /health did not return OK within 15 seconds"
                        exit 1
                    fi

                    # Personal formula for SP23-BSE-151 (N=151): score(x) = x * 9 + 8
                    GOT_5=$(curl -sf "${BASE_URL}/score?x=5" | tr -d '[:space:]')
                    echo "Check /score?x=5 -> got '${GOT_5}', expected '53'"
                    if [ "${GOT_5}" != "53" ]; then
                        echo "FAIL: /score?x=5 returned '${GOT_5}' instead of '53'"
                        exit 1
                    fi

                    GOT_10=$(curl -sf "${BASE_URL}/score?x=10" | tr -d '[:space:]')
                    echo "Check /score?x=10 -> got '${GOT_10}', expected '98'"
                    if [ "${GOT_10}" != "98" ]; then
                        echo "FAIL: /score?x=10 returned '${GOT_10}' instead of '98'"
                        exit 1
                    fi

                    BAD_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/score?x=abc")
                    echo "Check /score?x=abc -> HTTP ${BAD_CODE}, expected 400"
                    if [ "${BAD_CODE}" != "400" ]; then
                        echo "FAIL: /score?x=abc returned HTTP ${BAD_CODE} instead of 400"
                        exit 1
                    fi

                    echo "PASS: All smoke tests succeeded for ${CONTAINER_NAME} on port ${HOST_PORT}."
                '''
            }
        }
    }

    post {
        success {
            echo "SUCCESS: Build #${BUILD_NUMBER} deployed ${IMAGE_NAME}:${IMAGE_TAG} on port ${HOST_PORT} and passed all smoke tests."
        }
        failure {
            echo "FAILURE: Build #${BUILD_NUMBER} failed. Check the console output above; any previously running ${CONTAINER_NAME} container was left untouched if failure occurred before Deploy."
        }
        aborted {
            echo "ABORTED: Build #${BUILD_NUMBER} was aborted or manual approval timed out after 10 minutes."
        }
        always {
            echo 'Cleaning up unused/dangling Docker images...'
            sh 'docker image prune -f || true'
        }
    }
}
