buildscript {
	dependencies {
		classpath("org.ow2.asm:asm:9.8")
	}
}

plugins {
	java
	id("org.springframework.boot") version "4.0.6"
	id("io.spring.dependency-management") version "1.1.7"
	id("com.google.cloud.tools.jib") version "3.4.4"
}

group = "com.apiece"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-data-redis")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.kafka:spring-kafka")
	// SoldOutState 의 in-process fast-path 캐시.
	implementation("com.github.ben-manes.caffeine:caffeine:3.1.8")
	// 배출 타이머를 여러 서버 중 한 대만 돌리게 하는 분산 락. 저장소는 쓰던 Redis 재사용.
	implementation("net.javacrumbs.shedlock:shedlock-spring:6.6.0")
	implementation("net.javacrumbs.shedlock:shedlock-provider-redis-spring:6.6.0")
	runtimeOnly("com.mysql:mysql-connector-j")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.junit.jupiter:junit-jupiter")
	testImplementation("org.mockito:mockito-core")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

jib {
	from {
		image = "eclipse-temurin:25-jre"
		platforms {
			platform {
				architecture = "arm64"
				os = "linux"
			}
		}
	}
	to {
		image = "coupon-service"
		tags = setOf("latest", project.version.toString())
	}
	container {
		ports = listOf("8080")
		creationTime.set("USE_CURRENT_TIMESTAMP")
	}
}
