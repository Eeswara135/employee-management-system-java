# Build stage
FROM tomcat:10.1-jdk17-temurin AS build

WORKDIR /app

COPY . .

RUN mkdir -p WebContent/WEB-INF/classes \
    && find src -name "*.java" > sources.txt \
    && javac -encoding UTF-8 \
       -cp "lib-compile/tomcat-embed-core-10.1.28.jar:WebContent/WEB-INF/lib/*" \
       -d WebContent/WEB-INF/classes @sources.txt \
    && cp src/db.properties WebContent/WEB-INF/classes/db.properties \
    && jar -cf ems.war -C WebContent .

# Run stage
FROM tomcat:10.1-jdk17-temurin

RUN rm -rf /usr/local/tomcat/webapps/*

COPY --from=build /app/ems.war /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080

CMD ["catalina.sh", "run"]