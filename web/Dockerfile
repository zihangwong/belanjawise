# BelanjaWise web app for cloud hosts (Render, Railway, Fly.io...). Build from the project folder:
#   docker build -f web/Dockerfile -t belanjawise-web .
#   docker run -p 8080:8080 -e ADMIN_PASSWORD=change-me belanjawise-web
# Only src/ and web/src/ are copied in: never data/ or config.txt.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src ./src
COPY web/src ./web/src
RUN mkdir -p classes && javac --release 17 -encoding UTF-8 -d classes $(find src web/src -name '*.java')
# the merchant and app logos are served from the class path
RUN mkdir -p classes/belanjawise/web/logos && cp web/src/belanjawise/web/logos/*.png web/src/belanjawise/web/logos/*.svg classes/belanjawise/web/logos/

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/classes ./classes
# data/ is created inside the container. Without SUPABASE_URL and SUPABASE_SECRET_KEY it is lost when the
# container restarts; with them it is downloaded from Supabase at startup and uploaded after every change.
EXPOSE 8080
# Dates ("today", this month) are Malaysian time, not the server's UTC.
ENV TZ=Asia/Kuala_Lumpur
CMD ["java", "-cp", "classes", "belanjawise.web.WebMain"]
