#!/bin/sh

SCRIPT_DIR=$( dirname "$0" )
TARGET_DIR="${SCRIPT_DIR}/target"
MAIN_CLASS="${MAIN_CLASS:-com.koibots.scout.hub.Main}"
if [ '!' -d "${TARGET_DIR}" ] ; then
  mvn -f "$SCRIPT_DIR" compile dependency:copy-dependencies
elif [ '!' -d "${SCRIPT_DIR}/target/dependency" ] ; then
  mvn -f "$SCRIPT_DIR" dependency:copy-dependencies
fi
MAIN_JAR=$( echo "${TARGET_DIR}"/qr-scout-*.jar )
java -classpath "${TARGET_DIR}"/classes:"${MAIN_JAR}":"${TARGET_DIR}"'/app/*':"${TARGET_DIR}"'/dependency/*':"${SCRIPT_DIR}"/src/main/resources/ --enable-native-access=ALL-UNNAMED $JAVA_OPTS "$MAIN_CLASS" "$@"
