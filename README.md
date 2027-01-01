<p align="center"><img src="docs/assets/java-httpclient-banner.svg" width="100%" alt="java-httpclient: a green plug whose cable forms the letter J. Already plugged in."></p>

# Java-HttpClient

[![CI](https://github.com/topchiyski/java-httpclient/actions/workflows/ci.yml/badge.svg)](https://github.com/topchiyski/java-httpclient/actions/workflows/ci.yml)

**API tests in Java with no HTTP library: the JDK's built-in HttpClient, TestNG and a small logger.**

This is the code behind my LinkedIn article [API Testing in Java Without an HTTP Library: Built-In HttpClient + TestNG](https://www.linkedin.com/pulse/15-second-wait-before-test-1-even-starts-stoyan-topchiyski-qa1pf).

A small API testing project built on Java's built-in `java.net.http.HttpClient` (Java 11+), with [TestNG](https://testng.org/) for assertions and [SLF4J](https://www.slf4j.org/) for logging. The JDK client sends every request, so no other HTTP or REST library is needed. The tests call the public [httpbingo.org](https://httpbingo.org) echo service.

**Is the built-in client faster to start than REST Assured?** Yes, by about 0.6 seconds, and here is [the measurement with all its numbers](start-times/README.md).

Tag [`v1.0.0`](https://github.com/topchiyski/java-httpclient/tree/v1.0.0) is the version that was current when the article was published. The article was updated since; `main` is the version it describes now.

## Start here

- **JDK 25**, the latest long-term support (LTS) release. This project is built and tested on JDK 25 only and moves on with the next LTS release.
- Internet access (the tests call `https://httpbingo.org`, and the first run downloads Maven and the dependencies)

The Maven Wrapper downloads Maven automatically; a separate Maven installation is not required. On Windows, use `.\mvnw.cmd` instead of `./mvnw`.

```bash
./mvnw clean test
```

Expected result: `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`. If tests fail with connection errors, check that https://httpbingo.org is reachable.

### Run a single test class

```bash
./mvnw test -Dtest=StatusCheckTest
```

### Run from an IDE

In IntelliJ IDEA or Eclipse with the TestNG plugin, open any class under `src/test/java/tests` and run it directly.

### Run from a `main` method (`Main`)

`main.Main` runs all test classes through TestNG's programmatic API from a plain `main` method, then exits with a non-zero code if any test fails. Run it from your IDE, or from the command line:

```bash
./mvnw test-compile exec:java -Dexec.mainClass=main.Main -Dexec.classpathScope=test
```

## What's inside

```
java-httpclient/
├── pom.xml
├── mvnw, mvnw.cmd                 # Maven Wrapper for Linux/macOS and Windows
└── src/test/
    ├── java/
    │   ├── base/
    │   │   └── BaseApiTest.java        # Shared client, constants, and request/logging helpers
    │   ├── main/
    │   │   └── Main.java               # Runs all tests from a plain main method
    │   └── tests/
    │       ├── SimpleGetTest.java      # Minimal standalone GET example
    │       ├── CreateUserPostTest.java # POST with JSON body and Bearer token
    │       ├── HardDeadlineTest.java   # Whole-test deadline with @Test(timeOut = ...)
    │       ├── HeaderCheckTest.java    # Reading and checking response headers
    │       └── StatusCheckTest.java    # Data-driven status code checks (@DataProvider)
    └── resources/
        └── simplelogger.properties     # Puts the date and time on every log line
```

### The tests

| Test class           | Endpoint(s)                                  | What it checks |
|----------------------|----------------------------------------------|----------------|
| `SimpleGetTest`      | `GET /get`                                   | Status is 200 and the body is echoed back. Does not use `BaseApiTest`, so it shows the bare client API. |
| `CreateUserPostTest` | `POST /post`                                 | Sends a JSON text block with a Bearer token, then checks for status 200 and that the name is echoed. |
| `HardDeadlineTest`   | `GET /get`                                   | Status is 200, with the whole test, body included, limited to `TEST_TIMEOUT_MS`. |
| `HeaderCheckTest`    | `GET /get`                                   | `Content-Type` response header contains `application/json`. |
| `StatusCheckTest`    | `GET /status/200`, `/status/401`, `/status/404` | Each endpoint returns the expected status code. Uses `@DataProvider` and `BodyHandlers.discarding()`. |

### Core class: `BaseApiTest`

Test classes extend `BaseApiTest`, which provides:

- **`CLIENT`**: one `HttpClient` shared by the whole suite. It follows redirects (`Redirect.NORMAL`) and has a 5 second connect timeout.
- **`BASE_URL`**: `https://httpbingo.org`.
- **`requestTo(endpoint)`**: returns an `HttpRequest.Builder` with the full URL, a 10 second request timeout, and `Content-Type` / `Accept: application/json` headers already set.
- **`sendAndLog(request)`**: sends the request and logs the method, URI, status code, and response body.
- **Status constants**: `HTTP_OK`, `HTTP_UNAUTHORIZED`, `HTTP_NOT_FOUND`.
- **`TEST_TIMEOUT_MS`**: a 15 second hard deadline for `@Test(timeOut = TEST_TIMEOUT_MS)`. On Java 25, the request timeout only covers the status line and headers, so a server that stalls while sending the body could otherwise hang a test forever.

Example:

```java
public class HeaderCheckTest extends BaseApiTest {

    @Test
    public void testResponseHeaders() throws Exception {
        HttpRequest request = requestTo("/get").GET().build();
        HttpResponse<String> response = sendAndLog(request);

        String contentType = response.headers().firstValue("content-type").orElse("");
        Assert.assertTrue(contentType.contains("application/json"));
    }
}
```

### Logging

Logging uses `slf4j-simple` and goes to stderr, with the date and time on every line. Requests sent with `sendAndLog` log the method and URI, then the status code and the response body.

### Tech stack

- Java 25
- Maven, through the Maven Wrapper (no install needed)
- TestNG
- SLF4J with `slf4j-simple`

The exact versions are in [`pom.xml`](pom.xml) and in `.mvn/wrapper/maven-wrapper.properties`.

## How it is tested

Every push to `main` and every pull request runs all the tests on Linux and Windows, with JDK 25. They call the public [httpbingo.org](https://httpbingo.org), so a red run can also mean that service is down.

## Adding a new test

1. Create a class in `src/test/java/tests` that extends `BaseApiTest`.
2. Build a request with `requestTo("/your-endpoint")`.
3. Send it with `sendAndLog(request)`, or with `CLIENT.send(...)` if you need a different body handler.
4. Check the result with TestNG's `Assert` (argument order is `actual, expected`).

## About the author

I'm **Stoyan Topchiyski**, a test automation engineer and the creator of [**Kalinka**](https://github.com/topchiyski/kalinka), a free, open source place to learn testing.

Questions, ideas, or something I got wrong? Write to me on [LinkedIn](https://www.linkedin.com/in/stoyan-topchiyski/). All my work and all my accounts are on [my GitHub page](https://github.com/topchiyski).

**More of my repositories**

<p>
  <a href="https://github.com/topchiyski/playwright-maistor"><img src="https://raw.githubusercontent.com/topchiyski/playwright-maistor/main/docs/assets/maistor-banner.svg" width="32%" alt="playwright maistor"></a>
  <a href="https://github.com/topchiyski/istqb-hello-world"><img src="https://raw.githubusercontent.com/topchiyski/istqb-hello-world/main/docs/assets/istqb-hello-world-banner.svg" width="32%" alt="testing hello world"></a>
  <a href="https://github.com/topchiyski/var-good-bad-ugly"><img src="https://raw.githubusercontent.com/topchiyski/var-good-bad-ugly/main/docs/assets/var-good-bad-ugly-banner.svg" width="32%" alt="var: good, bad, ugly"></a>
</p>

## License

This project is licensed under the [MIT License](LICENSE).
