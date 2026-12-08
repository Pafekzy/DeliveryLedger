FROM gradle:8.14.3-jdk21 AS build
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle settings.gradle.kts build.gradle.kts ./
COPY --chown=gradle:gradle src/ src/
RUN gradle --no-daemon installDist

FROM eclipse-temurin:21-jre
RUN mkdir /data && chown 10001:10001 /data
COPY --from=build /home/gradle/project/build/install/deliveryledger /opt/deliveryledger
USER 10001:10001
ENV DELIVERYLEDGER_FILE=/data/tasks.tsv
VOLUME ["/data"]
ENTRYPOINT ["/opt/deliveryledger/bin/deliveryledger"]
CMD ["help"]
