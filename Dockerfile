FROM eclipse-temurin:25-jre-jammy
# Writer only, without a screen: converts uploaded Word 97-2003 (.doc) files to .docx. The fonts keep line breaks
# close to Word's.
RUN apt-get update \
    && apt-get install -y --no-install-recommends libreoffice-writer-nogui fonts-liberation \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY target/study-track-api-*.jar app.jar
EXPOSE 8084

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
