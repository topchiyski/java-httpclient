# How long does each HTTP tool need to start?

**Short answer: with Java's built-in client the first checked answer comes about 0.6 seconds sooner than with REST Assured. But most of the wait for one test is the build tool, not the HTTP library.**

The first version of my [LinkedIn article](https://www.linkedin.com/pulse/15-second-wait-before-test-1-even-starts-stoyan-topchiyski-qa1pf) said that heavy HTTP libraries make you wait. A reader asked for data. So I measured it, and then I corrected the article.

![Time from starting Java to the first checked answer, on Linux: built-in client with Jackson 475 ms, REST Assured 6 1,063 ms, REST Assured 7 1,136 ms](../docs/assets/start-times.png)

## The result

The time from starting Java to the first answer. Every number is the middle value of 30 starts, measured on 1 January 2027 with Java 25 in [this run on GitHub](https://github.com/topchiyski/java-httpclient/actions/runs/53147553687).

### With a check of the status code and one JSON value, as in most real tests

| Tool | Linux | Windows | Files it brings | Their size |
|------|------:|--------:|----------------:|-----------:|
| Built-in HttpClient, with Jackson for the JSON | 475 ms | 526 ms | 3 | 2.4 MB |
| REST Assured 6.3.0 | 1,063 ms | 1,129 ms | 15 | 11.6 MB |
| REST Assured 7.0.1, with `json-path-gpath` | 1,136 ms | 1,186 ms | 9 | 10.1 MB |

### With a check of the status code only

| Tool | Linux | Windows | Files it brings | Their size |
|------|------:|--------:|----------------:|-----------:|
| Java alone, no request | 27 ms | 46 ms | 0 | 0 MB |
| Built-in HttpClient | 303 ms | 334 ms | 0 | 0 MB |
| OkHttp 5.5.1 | 333 ms | 371 ms | 4 | 3.1 MB |
| REST Assured 6.3.0 | 379 ms | 428 ms | 15 | 11.6 MB |
| REST Assured 7.0.1 | 401 ms | 444 ms | 6 | 1.6 MB |

### The whole wait for one test, started through Maven

| | Linux | Windows |
|---|------:|--------:|
| From pressing Enter to the result | about 3.7 s | about 4.2 s |
| The test itself, with a request over the internet | about 0.6 s | about 0.6 s |

## What the numbers say

- **The HTTP library costs part of a second, not many seconds.** And it costs it once for each start of Java, not once for each test.
- **The JSON check is the expensive part of REST Assured.** That is where Groovy is loaded.
- **REST Assured 7 is not faster at the start**, although it now sends its requests with the same built-in client. It brings far fewer files when you check only the status code.
- **The build tool takes most of the wait.** Changing the HTTP library will not fix a slow build.

## How it was measured

- Every measurement starts a new Java process, so nothing is warmed up by an earlier test.
- The answer comes from a small server on the same computer, so the internet has no part in the result. Only the Maven table uses the internet.
- The tools take turns, and the turn order moves in every round. The first 3 rounds are thrown away, the next 30 count.
- The time stops when the answer is printed. What a tool does while it closes is not counted.

Every single time is in [`results`](results). The program is [`MeasureStartTimes.java`](MeasureStartTimes.java), and each tool has its own small folder with one class.

## What this does not say

- GitHub's computers differ from run to run. In two earlier runs all the times were up to a third lower or higher, but the order of the tools stayed the same.
- It measures the start only. It says nothing about thousands of requests, and nothing about how pleasant a tool is to use.
- The versions are the ones of 1 January 2027, and they stay fixed so that the page matches the code.

## Run it yourself

You need JDK 25. In the folder `start-times`:

```bash
../mvnw -f pom.xml package
java MeasureStartTimes.java
```

On Windows, use `..\mvnw.cmd` instead of `../mvnw`. It takes about 3 minutes. Found a mistake in the method? Please [open an issue](https://github.com/topchiyski/java-httpclient/issues).
