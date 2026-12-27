@ECHO OFF

IF "%MAIN_CLASS%"=="" (
  set MAIN_CLASS=com.koibots.scout.hub.Main
)
mvn compile dependency:copy-dependencies
java -classpath "target/classes;target/app/*;target/dependency/*;src/main/resources/" "%MAIN_CLASS%" %*
