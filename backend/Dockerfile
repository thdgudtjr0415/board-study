# eclipse-temurin(java의 한 종류(배포판))
# 지금 자바 17, jre -> 이건 실행에 필요한 것들만 담음
FROM eclipse-temurin:17-jre
COPY build/libs/board-study-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]