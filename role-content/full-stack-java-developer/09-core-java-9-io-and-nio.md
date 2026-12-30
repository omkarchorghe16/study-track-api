# Topic: Core Java

# Subtopic: Java I/O and NIO

# Lesson

## TEXT Big picture
I/O stands for input and output: everything that goes in and out of a program, such as files, network and console. Java has two generations. The older one, java.io, thinks in streams through which data flows. The newer one, java.nio, brings Path and Files for convenient work with files, and channels and buffers for very fast access. In daily life, you mostly use Files. Behind it is one insight: the outside world is thousands of times slower than memory, and it can fail at any time.

## TEXT Level 1: Basics
Think of water. A stream is a pipe: data comes in one after another, and you see only what is flowing by at the moment. You do not need a tank for the entire lake.

You can put adapters on a pipe: one that collects (buffer), one that translates (bytes to letters), one that compresses. And at the end, the tap has to be closed. Our example: exporting rentals to a file and importing them again.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Byte stream | Raw data | Photo, PDF |
| Character stream | Text with an encoding | CSV export |
| Buffer | Intermediate store that saves accesses | 8 KB at a time |
| Encoding | Rule from bytes to letters | UTF-8 |
| Path and Files | Modern way of working with files | Files.lines(path) |
| Channel | Fast connection to a file or network | FileChannel |
| Serialization | Object to bytes and back | JSON instead |

## STEPS Level 2: Working knowledge
Rules that prevent most problems:
1. Use Path and Files, not File.
2. Open everything in try-with-resources.
3. State the encoding for text: StandardCharsets.UTF_8.
4. Do not read large files completely into memory, but row by row.
5. Use a buffer when reading or writing small pieces.
6. Write first into a temporary file, then rename. So nobody sees half a file.
7. Check paths that come from users. They must not lead out of the folder.
8. For exchanging objects, take JSON or a similar format, not the serialization of Java.
9. Expect every access to fail, and say in the message which file it was.

## DIAGRAM Adapters on a pipe
File on disk -> FileInputStream : bytes
FileInputStream -> GZIPInputStream : unpacks
GZIPInputStream -> InputStreamReader : bytes to letters
InputStreamReader -> BufferedReader : collects
BufferedReader -> Your program : line by line

## TEXT Level 3: Advanced
java.io is built with the decorator pattern: each stream wraps another and adds one ability. If you close the outermost, all inner ones are closed too.

Blocking means that a thread waits until data is there. For networks with many connections, NIO offers selectors: one thread watches thousands of connections. Netty is built on this. With virtual threads, simple blocking code scales similarly well.

What is written is not yet on the disk. First it is in the buffer of the program, then in the buffer of the operating system. flush empties the first, force of a FileChannel the second. For important data, you need both.

Since Java 18, UTF-8 is the default for text. Before, it depended on the operating system, which explains many broken umlauts.

## CODE Production example
Transforming a large file line by line. It works with any size, because only one line at a time is in memory. The target only gets its final name when everything has been written.
```java
static long exportFinished(Path source, Path target) throws IOException {
    Path folder = target.toAbsolutePath().getParent();
    Path temporary = Files.createTempFile(folder, "export-", ".tmp");
    long written = 0;
    try {
        try (BufferedReader in = Files.newBufferedReader(source, StandardCharsets.UTF_8);
             BufferedWriter out = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.endsWith(";FINISHED")) {
                    out.write(line);
                    out.write('\n');
                    written++;
                }
            }
        }
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        return written;
    } finally {
        Files.deleteIfExists(temporary);          // only still there after an error
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Bytes or letters? Why a buffer? | Streams, readers and writers |
| How do I store objects? | Serialization |
| How do I search folders and copy files? | NIO Files and Paths |

## TEXT Level 4: Architect
In the cloud, local files are temporary. A container loses them at a restart, and a second instance does not see them. Permanent things belong in object storage or the database. The local disk is only an intermediate place.

Large amounts should flow, not pile up. An upload of 2 GB should go from the network directly to the storage, without ever lying completely in memory. It is even better for the browser to upload directly with a signed link.

Files are also an interface. Agree on the encoding, separators, names and how the receiver recognises that a file is complete.

## TEXT A design decision
Partners deliver a file with 3 million rows every night. Option one: read everything, then save. Option two: line by line in portions of 1,000. Option three: leave the import to the database with COPY.

The team chooses option two: it needs little memory, wrong rows go into an error file, and after a crash it continues at the last portion. Option three would be the fastest, but checks and error messages per row would be missing. For clean internal data, it would be the first choice.

## LIST Common mistakes
- Not closing streams. "Too many open files". try-with-resources.
- Reading everything at once. Memory full. Line by line.
- No encoding stated. Broken umlauts. UTF-8.
- Writing directly to the target. Half a file is visible. Rename at the end.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Byte or character stream? | Raw data, text with an encoding |
| Working | How do you read a 10 GB file? | Line by line, buffer |
| Advanced | When is data really on the disk? | flush, force, operating system |
| Architect | Where do you store files in the cloud? | Object storage, not in the container |

## LIST Remember
- Data flows, it does not pile up.
- Files and Path first.
- Always close, always state the encoding.
- Write temporarily, then rename.
- Local files are temporary.

# Subtopic: Java I/O and NIO › Streams, readers and writers

# Lesson

## TEXT Big picture
A stream lets data flow through the program in small pieces, no matter whether it comes from a file, from the network or from memory. There are two families: InputStream and OutputStream for raw bytes, Reader and Writer for text. The code that uses them does not need to know where the data comes from. This is why the same method can read from a file and, in a test, from a text in memory. These streams have nothing to do with the Stream API for collections, only the name is the same.

## TEXT Level 1: Basics
Think of a conveyor belt. Packages come one by one, you take one, process it, and take the next. The belt carries bytes. If you want letters, you need a translator at the belt who knows the language: the encoding.

Without a buffer, someone would run to the warehouse for each package. With a buffer, a whole pallet is brought, and you take from it. Our example: photos and reports of damaged bikes.

## TABLE Key terms
| Term | Meaning | Small example |
| InputStream | Reads bytes | in.read(buffer) |
| Reader | Reads characters | reader.read() |
| InputStreamReader | Bridge from bytes to characters | With UTF-8 |
| BufferedReader | Buffer and readLine | Lines |
| End of the stream | read gives -1, readLine gives null | Loop ends |
| flush | Empty the buffer | writer.flush() |
| transferTo | Pass everything on | in.transferTo(out) |

## CODE First example
The number of bytes and of characters differs as soon as something other than plain English letters appears.
```java
byte[] raw = "Zürich".getBytes(StandardCharsets.UTF_8);
System.out.println(raw.length);                                    // 7, the ü needs two

InputStream bytes = new ByteArrayInputStream(raw);
System.out.println(bytes.read());                                  // 90, the code of Z

Reader characters = new InputStreamReader(new ByteArrayInputStream(raw), StandardCharsets.UTF_8);
int count = 0;
while (characters.read() != -1) {
    count++;
}
System.out.println(count);                                         // 6
```

## STEPS Level 2: Working knowledge
Working with streams:
1. Text? Reader and Writer. Everything else: InputStream and OutputStream.
2. Get them from Files: newInputStream, newBufferedReader and so on.
3. Open in try-with-resources. If you did not open it yourself, do not close it either.
4. Wrap in a buffer if you read or write small pieces.
5. read(buffer) returns how many bytes really came. It can be fewer than the buffer holds.
6. For copying: in.transferTo(out).
7. For small things: readAllBytes, with a limit readNBytes.
8. After writing to a connection that remains open: flush.
9. In your own methods, accept InputStream or Reader, not a file name. Then it can be tested.

## DIAGRAM Reading with a buffer
Program -> BufferedReader : readLine
BufferedReader -> Its buffer : still something there?
Its buffer -> Program : yes, at once
Its buffer -> Operating system : empty: fetch 8 KB
Operating system -> Disk : if necessary
Operating system -> Its buffer : fills

## TEXT Level 3: Advanced
Why do buffers matter so much? Every read without a buffer is a call into the operating system and costs perhaps a microsecond, whether for one byte or 8,000. For a file of 100 MB read byte by byte, this makes minutes instead of a fraction of a second.

A frequent mistake: in.read(buffer) is called once and it is assumed that the buffer is full. With files this mostly works by chance, with networks it does not. Either loop until -1, or use readNBytes.

available says how much can be read without waiting. It does not say how large the rest is. Never use it to determine the size.

Reading bytes in blocks and turning each block into a String is wrong: a character of two or more bytes can lie on the border. An InputStreamReader remembers the beginning.

InputStreamReader and Files.newBufferedReader handle invalid bytes differently: the first puts in a replacement character, the second throws a MalformedInputException.

Closing: the outermost closes the inner ones. With writers, close also flushes. If the program ends without close, the last piece is missing. PrintWriter swallows errors; only checkError tells you.

System.in should not be closed, since it cannot be opened again.

A stream can only be read once. If you need the content twice, for example for a checksum and for saving, use DigestInputStream, which calculates while passing through, instead of keeping everything in memory.

## CODE Production example
Saving an upload with a size limit and a checksum while it flows through. It is better than readAllBytes: memory use stays at 8 KB, a file that is too large is stopped early, and the checksum costs no second pass.
```java
record Stored(long bytes, String sha256) {}

static Stored store(InputStream upload, OutputStream target, long maxBytes) throws IOException {
    MessageDigest digest;
    try {
        digest = MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException e) {
        throw new IllegalStateException("every JVM must have SHA-256", e);
    }
    byte[] buffer = new byte[8192];
    long total = 0;
    int read;
    while ((read = upload.read(buffer)) != -1) {        // may be fewer than 8192
        total += read;
        if (total > maxBytes) {
            throw new IOException("upload is larger than " + maxBytes + " bytes");
        }
        digest.update(buffer, 0, read);
        target.write(buffer, 0, read);                  // only the part that was read
    }
    target.flush();
    return new Stored(total, HexFormat.of().formatHex(digest.digest()));
}
```

## TABLE This or that
| Task | Good choice | Unsuitable |
| Text line by line | BufferedReader, Files.lines | FileInputStream.read |
| Copy a photo | transferTo, Files.copy | Reader, destroys bytes |
| Small configuration | Files.readString | A loop by hand |
| Many small pieces | Buffered variant | Without a buffer |
| Choose when | Text: Reader. Rest: stream | Mixing both |

## TEXT Level 4: Architect
Design interfaces so that they can flow. A method byte[] createReport() forces the entire report into memory; void writeReport(OutputStream out) does not. With 50 users at the same time and 20 MB each, this is the difference between 1 GB and almost nothing.

Every input from outside needs a limit. Without one, a single request can fill the memory. This also applies to unpacking: a zip file of 1 MB can become 10 GB.

Streaming has a price: if an error occurs in the middle, the first half has already been sent, and the status 200 as well. For small answers, it is therefore better to create everything first.

## TEXT A design decision
Customers download their yearly statement as a CSV. Option one: build it in a StringBuilder. Option two: write directly into the response. Option three: create it in the background and store it.

The team chooses option two, with a cursor on the database: memory use remains constant, and the download begins immediately. For business customers with 500,000 rentals, where creating takes minutes, option three is added, because a connection of several minutes breaks off too often.

## LIST Common mistakes
- write(buffer) instead of write(buffer, 0, read). Old data at the end. The number that was read.
- Text through byte streams with new String per block. Broken characters. Reader.
- No flush on an open connection. The other side waits. flush.
- Copying images with a Reader. Destroyed. Byte streams.
- readAllBytes for uploads. Memory full. A limit and a loop.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does read return at the end? | -1, readLine null |
| Working | Why a buffer? | Calls to the operating system |
| Advanced | Why can characters break at a block border? | Several bytes per character |
| Architect | How do you deliver large reports? | OutputStream, cursor, background |

## LIST Remember
- Bytes for data, characters for text.
- Always a buffer for small pieces.
- Respect the number that was read.
- Whoever opens closes.
- Accept streams instead of file names.
- Every input needs a limit.

# Questions

## THEORY MEDIUM
Why is it much slower to read a file byte by byte without a buffer, although the same number of bytes is read?
ANSWER: Each `read()` on a `FileInputStream` is a call into the operating system. The switch costs roughly the same whether one byte or 8,000 are fetched. For 100 million bytes, that is 100 million switches. A `BufferedInputStream` fetches 8 KB at once and serves the following calls from memory, so there are only about 12,000. If you already read with your own large array, an additional buffer brings nothing.
WHY: The same principle applies everywhere where one crossing is expensive: many small database queries, many small network calls. Collecting is nearly always the largest gain.

## MULTIPLE_CHOICE MEDIUM
Which loop copies a stream correctly?
OPTIONS:
( ) `while (in.available() > 0) out.write(in.read());`
( ) `while (in.read(buf) != -1) out.write(buf);`
(*) `while ((n = in.read(buf)) != -1) out.write(buf, 0, n);`
( ) `in.read(buf); out.write(buf);`
ANSWER: `read` can deliver fewer bytes than fit into the array. Only as many as were really read may be written; `-1` marks the end.
WHY: The second variant writes remains of the previous round at the end. `available` can be 0 although more is coming. Since Java 9, `in.transferTo(out)` does the right thing in one line.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.io.*;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Writer out = new BufferedWriter(new OutputStreamWriter(bytes, StandardCharsets.UTF_8));
        out.write("é1");
        System.out.println(bytes.size());
        out.flush();
        System.out.println(bytes.size());

        InputStream in = new ByteArrayInputStream(new byte[]{10, -1, 30});
        System.out.println(in.read() + " " + in.read() + " " + in.read() + " " + in.read());

        BufferedReader lines = new BufferedReader(new StringReader("a\n\nb"));
        System.out.println(lines.readLine() + "|" + lines.readLine() + "|" + lines.readLine() + "|" + lines.readLine());
    }
}
```
ANSWER: It prints `0`, `3`, `10 255 30 -1` and `a||b|null`. Before `flush`, the text is still in the buffer. `é` needs two bytes in UTF-8. `read` returns values from 0 to 255, so the byte -1 becomes 255 and is not confused with the end. An empty line is an empty text, only the end is `null`.
WHY: This is why `read` returns an `int` and not a `byte`: otherwise, the end could not be distinguished from a normal value.

## CODING MEDIUM
Write a method that counts how often each word occurs in a text from a `Reader`. Upper and lower case should not matter. The text can be larger than the memory.
ANSWER: Read line by line and split each line at everything that is not a letter. Only the different words are kept in memory, not the text. The method does not close the `Reader`, because it did not open it.
WHY: `\\P{L}+` means "one or more characters that are not letters" and thereby also knows umlauts; `\\W` would treat them as separators. If the file consists of a single huge line, `readLine` would still fill the memory; then one would need to read by blocks.
EXAMPLE:
```java
static Map<String, Integer> countWords(Reader source) throws IOException {
    Map<String, Integer> counts = new TreeMap<>();
    BufferedReader lines = new BufferedReader(source);
    for (String line = lines.readLine(); line != null; line = lines.readLine()) {
        for (String word : line.toLowerCase(Locale.ROOT).split("\\P{L}+")) {
            if (!word.isEmpty()) {
                counts.merge(word, 1, Integer::sum);
            }
        }
    }
    return counts;
}
```

## SCENARIO MEDIUM
Since a service was moved into a container, names with umlauts have been displayed as "MÃ¼ller" in an import, and in another export as "M?ller". On the developers' computers, everything is right. Explain both and correct them.
ANSWER: "MÃ¼ller" arises when UTF-8 bytes are read with a one-byte encoding such as ISO-8859-1: the two bytes of ü become two characters. "M?ller" arises when writing with an encoding that does not know ü, such as US-ASCII. The cause: somewhere no encoding is stated, and the default is used. Up to Java 17, this depended on the operating system, and in a slim container it is often ASCII. I look for `new FileReader(file)`, `getBytes()`, `new String(bytes)` and `InputStreamReader` without an encoding and add `StandardCharsets.UTF_8`; for the partner file, what was agreed. As an immediate measure, `-Dfile.encoding=UTF-8` helps. A test with "Müller, Łódź" prevents it from returning. Data that has already been stored wrongly must be repaired: "Ã¼" can be converted back, "?" cannot, there I need the original file.
WHY: Since Java 18, UTF-8 is the default everywhere. The encoding of the other side does not change by this, so stating it explicitly remains right.

# Subtopic: Java I/O and NIO › Serialization

# Lesson

## TEXT Big picture
Serialization turns an object into a sequence of bytes, so that it can be stored or sent. Deserialization creates an object from them again. Java has had its own mechanism for this since 1997: implement Serializable, and it works. This convenience has turned out to be one of the largest security problems of Java, because reading foreign bytes can execute code. Today, one uses JSON or binary formats with a schema. You still need to know the old mechanism, because it lives on in sessions, caches and exceptions.

## TEXT Level 1: Basics
Think of furniture that is taken apart for moving. At the destination, it is assembled according to the instructions. If the instructions have changed meanwhile, the parts do not fit.

And if a stranger sends you a parcel with "please assemble", you should first check what is inside before you simply follow the instructions. Our example: a shopping basket or a session in a cache.

## TABLE Key terms
| Term | Meaning | Small example |
| Serializable | Marker: may be converted | implements Serializable |
| ObjectOutputStream | Writes objects | writeObject(x) |
| transient | Leave this field out | transient String password |
| serialVersionUID | Version of the class | 1L |
| Object graph | All objects that are attached | Customer with addresses |
| Schema | Description of the format | Avro, Protobuf |

## CODE First example
There and back in memory. The transient field is empty afterwards, the constructor of the record is run.
```java
class Session implements Serializable {
    private static final long serialVersionUID = 1L;
    final String user;
    final transient String token;            // must not get out

    Session(String user, String token) {
        this.user = user;
        this.token = token;
    }
}

ByteArrayOutputStream bytes = new ByteArrayOutputStream();
try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
    out.writeObject(new Session("ana", "secret"));
}
try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
    Session copy = (Session) in.readObject();
    System.out.println(copy.user + " " + copy.token);       // ana null
}
```

## STEPS Level 2: Working knowledge
What to do today:
1. New interfaces and storage: JSON for readability, Protobuf or Avro for large amounts.
2. Create separate types for it, not the internal classes. Then the inside can change.
3. Never read Java serialization from a source that you do not control.
4. If a library demands Serializable, for example for sessions: declare serialVersionUID and keep the class small.
5. Mark secret and derived fields with transient.
6. Every attached object must be serializable, too, or a NotSerializableException comes.
7. Where it cannot be avoided, set a filter for permitted classes.
8. Test reading old data before each change to the class.

## DIAGRAM Way of an object to another service
Rental (internal) -> RentalMessage : convert
RentalMessage -> JSON text : write
JSON text -> Queue or cache : bytes
Queue or cache -> JSON text of the receiver : read
JSON text of the receiver -> Check : required fields, limits
Check -> Own type of the receiver : create

## TEXT Level 3: Advanced
Why is it dangerous? readObject creates every class named in the bytes, if it is on the classpath, and calls its readObject methods. Attackers build chains from classes of known libraries, at the end of which a command is executed. It happens during reading, before your cast. Checking afterwards is too late. A filter, ObjectInputFilter, checks the classes beforehand.

No constructor of the class is called. The JVM creates the object directly and fills the fields. So your checks do not run, and an invalid object can arise. For normal classes, only the constructor of the first parent class that is not serializable is run. Records are the exception: they are always created through their constructor.

Without your own serialVersionUID, the compiler result is used to calculate one. Even an added method changes it, and old data can no longer be read. With your own, new fields get their default value, and removed ones are ignored. Changing the type of a field remains incompatible.

readResolve replaces the read object with another. A singleton needs this, or a second one arises. Enums are safe by themselves.

With JSON there are traps, too: libraries that take the class name from the text have the same security hole. In Jackson, do not switch on default typing for foreign data.

Money and long in JSON: JavaScript reads numbers above 2 to the power of 53 inexactly. Transfer large ids as text.

## CODE Production example
Reading old Java data safely, as long as it still exists. The filter permits only named classes and limits depth and amount. It is better than a cast after reading, since harmful classes are not even created.
```java
static <T> T readTrusted(byte[] data, Class<T> type, Set<Class<?>> alsoAllowed)
        throws IOException, ClassNotFoundException {
    ObjectInputFilter filter = info -> {
        if (info.depth() > 10 || info.references() > 10_000 || info.arrayLength() > 10_000) {
            return ObjectInputFilter.Status.REJECTED;
        }
        Class<?> wanted = info.serialClass();
        if (wanted == null) {
            return ObjectInputFilter.Status.UNDECIDED;           // only a check of the limits
        }
        return wanted == type || alsoAllowed.contains(wanted)
                ? ObjectInputFilter.Status.ALLOWED
                : ObjectInputFilter.Status.REJECTED;
    };
    try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(data))) {
        in.setObjectInputFilter(filter);
        return type.cast(in.readObject());
    }
}
```

## TABLE This or that
| Aspect | Java serialization | JSON | Protobuf, Avro |
| Readable | No | Yes | No |
| Other languages | No | Yes | Yes |
| Size | Large | Medium | Small |
| Changes | Fragile | Tolerant, by agreement | Rules in the schema |
| Security | Dangerous | Good without type names | Good |
| Choose when | Only old systems | Interfaces, default | Large amounts, streams |

## TEXT Level 4: Architect
Stored data lives longer than code. As soon as objects lie in a cache or a queue, their form is an interface between the old and the new version of your own service. During a release, both run at the same time. So add fields, do not rename, and only remove them when nobody reads them any more.

Give stored data a version, and give the cache a key prefix with this version. Then a new version simply begins with an empty cache instead of failing with old entries.

Define for each format who may change it and how compatibility is checked, for example with a schema registry.

## TEXT A design decision
Sessions should be shared between servers. Option one: Java serialization in Redis, the default setting of the library. Option two: JSON in Redis. Option three: no session, but a signed token.

The team chooses option two: readable when searching for errors, robust when classes change, and without the known security hole. It keeps the content small: user id, language, basket. Option three would be suitable if no state were needed, but blocking someone immediately would become harder.

## LIST Common mistakes
- Reading foreign bytes with readObject. Code execution. JSON, or a filter.
- No serialVersionUID. Old data unreadable after each change. Declare it.
- Storing internal classes. The inside is fixed for ever. Own types.
- Forgetting secrets. Passwords in the cache. transient or leave out.
- Renaming fields. Old messages lose values. Add, then remove later.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does transient do? | Field is left out |
| Working | What is serialVersionUID for? | Compatibility of the version |
| Advanced | Why is deserialization dangerous? | Chains of classes, before the cast, filter |
| Architect | How do you change a stored format? | Add, both versions, schema |

## LIST Remember
- JSON first, Java serialization never for something new.
- Never read foreign bytes as objects.
- Own types for the outside.
- Constructors are skipped, except for records.
- Two versions always run at the same time.

# Questions

## THEORY HARD
Why is `ObjectInputStream.readObject()` dangerous with foreign data, even if the result is immediately cast to the expected class?
ANSWER: The cast takes place after reading. While reading, every class named in the data is already created, provided it is on the classpath, and special methods such as `readObject` are run. Attackers put together a chain from classes of widespread libraries that ends in the execution of a command. The cast then fails, but the damage has been done. Protection: do not use Java serialization for foreign data at all; otherwise an `ObjectInputFilter` that only permits named classes and is asked before creation.
WHY: The list of permitted classes is safer than a list of forbidden ones, as new chains are always being found. The same danger exists with JSON or YAML libraries that take the class name from the data.

## MULTIPLE_CHOICE HARD
A serializable class checks in its constructor that `cents >= 0`. Can an object with negative `cents` arise when reading?
OPTIONS:
( ) No, the constructor is always run when reading
(*) Yes, a normal class is filled without its constructor
( ) No, the JVM remembers the check in the bytes
( ) Yes, but only if the field is `transient`
ANSWER: When reading, the JVM creates the object without a constructor and sets the fields directly. Manipulated bytes thus bypass the check.
WHY: With a record, the constructor is run, so the check holds. For normal classes, one repeats it in a `readObject` method, or passes everything through a small stand-in object (serialization proxy).

## CODE_OUTPUT HARD
What does this program print?
```java
import java.io.*;

public class Main {
    static class Plain implements Serializable {
        int n;
        transient int t = 5;
        static int s = 1;
        Plain(int n) { this.n = n; System.out.print("P "); }
    }
    record Rec(int n) implements Serializable {
        Rec { System.out.print("R "); }
    }

    static Object copy(Object o) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(b)) { out.writeObject(o); }
        return new ObjectInputStream(new ByteArrayInputStream(b.toByteArray())).readObject();
    }

    public static void main(String[] args) throws Exception {
        Plain p = new Plain(3);
        Plain.s = 9;
        Plain q = (Plain) copy(p);
        System.out.println(q.n + " " + q.t + " " + Plain.s + " " + (p == q));
        System.out.println(copy(new Rec(4)));
    }
}
```
ANSWER: It prints `P 3 0 9 false` and `R R Rec[n=4]`. The constructor of the normal class runs only once, when creating it. `t` is `transient` and has 0 afterwards, not 5, because the initial value is not set either. Static fields do not belong to the object. For the record, the constructor runs both when creating and when reading.
WHY: The 0 instead of 5 surprises many. A `transient` field must therefore either tolerate its default value or be set again in `readObject`.

## CODING MEDIUM
Write a method that checks whether an object can be serialised completely, including everything attached to it. It should return the name of the class that prevents it, or an empty `Optional`.
ANSWER: The most reliable way is to try it: write into an output that throws everything away. If an attached object is not serialisable, a `NotSerializableException` comes, whose message is the class name.
WHY: Checking `instanceof Serializable` would only look at the outermost object. Such a test is useful for sessions: they are often only stored in production, and in development nobody notices a missing `Serializable`.
EXAMPLE:
```java
static Optional<String> notSerializable(Object value) {
    try (ObjectOutputStream out = new ObjectOutputStream(OutputStream.nullOutputStream())) {
        out.writeObject(value);
        return Optional.empty();
    } catch (NotSerializableException e) {
        return Optional.of(e.getMessage());
    } catch (IOException e) {
        throw new UncheckedIOException(e);
    }
}
```

## SCENARIO MEDIUM
During each release, old and new instances run side by side for ten minutes. They share a queue with JSON messages. In the new version, the field `price` was renamed to `priceCents`. What happens, and how should it be done?
ANSWER: The new instances write `priceCents`, the old ones look for `price` and find nothing: depending on the library, an error or, worse, 0. The other way round, new instances read old messages without `priceCents`. A rename must therefore be spread over several releases. First: the new version writes both fields and reads the new one, falling back to the old. Second, when all instances have this version and no old messages are left in the queue: only the new field is read. Third: the old one is no longer written. I also set readers to ignore unknown fields, but report missing required fields as errors instead of assuming 0. A test that reads stored example messages of the previous version prevents such a thing in the future.
WHY: The pattern is called "expand and contract" and also applies to database columns and interfaces. Rolling back must work as well: the old version then reads messages of the new one.

# Subtopic: Java I/O and NIO › NIO Files and Paths

# Lesson

## TEXT Big picture
java.nio.file, introduced with Java 7, is the modern way of working with files. Path describes a place, Files contains the actions: read, write, copy, move, search. The older class File had real weaknesses: delete only returned false and did not say why, links and permissions were hardly supported, and large folders were loaded entirely into memory. With Files, each failure throws an exception with a reason. Most tasks are done in one line.

## TEXT Level 1: Basics
Think of an address and of the post office. Path is the address on an envelope. It can be written even if no house stands there. Files is the post office that does something with it: deliver, check, forward.

So creating a Path never touches the disk. Only a method of Files does. Our example: a folder with photos of damage reports, one subfolder per bike.

## TABLE Key terms
| Term | Meaning | Small example |
| Path.of | Create an address | Path.of("photos", "B-1") |
| resolve | Append | folder.resolve("a.jpg") |
| normalize | Remove dots | a/../b becomes b |
| Files.lines | Lines as a lazy stream | Must be closed |
| Files.walk | Folder with everything below | Must be closed |
| Atomic move | Rename in one step | ATOMIC_MOVE |
| WatchService | Reports changes in a folder | New file |

## CODE First example
Create, write, read, search. The try around the stream closes the open folder.
```java
Path folder = Files.createTempDirectory("photos");
Path file = folder.resolve("B-1").resolve("report.txt");
Files.createDirectories(file.getParent());
Files.writeString(file, "flat tyre\nbell missing\n");

System.out.println(Files.readAllLines(file).size());               // 2
System.out.println(folder.relativize(file).getNameCount());        // 2

try (Stream<Path> all = Files.walk(folder)) {
    System.out.println(all.filter(Files::isRegularFile).count());  // 1
}
System.out.println(Files.deleteIfExists(folder.resolve("none")));  // false
```

## STEPS Level 2: Working knowledge
The most frequent tasks:
1. Small text file: readString, writeString. Default is UTF-8.
2. Large text file: Files.lines or newBufferedReader, in try.
3. Add to a file: StandardOpenOption.APPEND.
4. Create only if it does not exist: CREATE_NEW. This is one step and safe with several processes.
5. Copy and move: Files.copy, Files.move, with REPLACE_EXISTING if wanted.
6. List a folder: Files.list for one level, Files.walk for all, both in try.
7. Delete: deleteIfExists. A folder must be empty.
8. Temporary: createTempFile, and delete in finally.
9. Names from users: resolve, normalize, and then check whether it still lies in the folder.

## DIAGRAM Checking a path from outside
Name from the user -> folder.resolve(name) : append
folder.resolve(name) -> normalize() : resolve the dots
normalize() -> startsWith(folder)? : check
startsWith(folder)? -> Open the file : yes
startsWith(folder)? -> Refuse with 404 : no

## TEXT Level 3: Advanced
Checking and then acting is a race. if (!Files.exists(p)) Files.createFile(p) can fail, because in between another process creates the file. createFile itself is atomic: just try and handle FileAlreadyExistsException.

Path traversal: folder.resolve("../../etc/passwd") leads out. And resolve with an absolute path returns only this one, the folder is dropped. After normalize, startsWith must be checked with a Path, not with text: as text, "/data/photos-secret" also begins with "/data/photos". Symbolic links can still lead out; toRealPath follows them, but requires that the file exists.

Moving with ATOMIC_MOVE: either the old or the new state is visible. It only works within one file system. Between two, Files.move copies and deletes, which is not atomic.

Streams from Files.list, walk and lines keep something open. Without try, "Too many open files" comes after some thousand calls.

Errors in the middle of Files.lines come as an UncheckedIOException, because lambdas do not allow checked ones.

WatchService reports changes, but events can be lost (OVERFLOW), and on network drives it often does not work. So always add a regular complete look.

FileChannel is for special things: jumping to a position, locking a file, transferTo without a detour through the program, and memory mapping, where the file appears like an array.

For tests, there are file systems in memory, such as Jimfs, and @TempDir in JUnit.

## CODE Production example
Opening files of users safely. It is better than checking the text for "..": the check is done on the finished path, so absolute paths and tricks with dots are covered, and links are followed before the decision.
```java
final class PhotoStore {
    private final Path root;

    PhotoStore(Path root) throws IOException {
        this.root = Files.createDirectories(root).toRealPath();
    }

    /** Creates the file; fails if it exists already. */
    Path save(String name, InputStream content) throws IOException {
        Path target = inside(name);
        Files.createDirectories(target.getParent());
        Files.copy(content, target);                          // never overwrites
        return target;
    }

    InputStream open(String name) throws IOException {
        Path real = inside(name).toRealPath();                // follows links, must exist
        if (!real.startsWith(root)) {
            throw new NoSuchFileException(name);
        }
        return Files.newInputStream(real);
    }

    private Path inside(String name) throws IOException {
        Path target;
        try {
            target = root.resolve(name).normalize();
        } catch (InvalidPathException e) {
            throw new NoSuchFileException(name);
        }
        if (!target.startsWith(root) || target.equals(root)) {
            throw new NoSuchFileException(name);              // says nothing about the reason
        }
        return target;
    }
}
```

## TABLE This or that
| Task | File (old) | Files and Path |
| Delete fails | false, without a reason | Exception with a reason |
| Large folder | Everything into an array | Lazy stream |
| Links, permissions | Hardly | Yes |
| Copy | By hand | One line |
| Choose when | Old interfaces demand it, toPath converts | Always |

## TEXT Level 4: Architect
A folder on the server is a decision with consequences: it binds the service to one machine, needs a backup and fills up. In the cloud, object storage such as S3 is the usual place for files. There, there are no real folders and no renaming in one step; a "move" is copying and deleting.

Therefore hide the storage behind a small interface of your own: save, open, delete. Locally it can be a folder, in production object storage.

Never use the name given by the user as the file name. Create your own key, and store the original name in the database.

## TEXT A design decision
Photos of damage: 2,000 per day, 3 MB each. Option one: a folder on the server. Option two: in the database. Option three: object storage, with the key in the database.

The team chooses option three: 6 GB per day would make backups of the database slow, and a folder would not be visible to the second instance. The browser uploads directly with a signed link, so the photos do not even flow through the service. For ten small logos, option two would be the simplest.

## LIST Common mistakes
- Files.walk without try. Too many open files. try-with-resources.
- Checking exists before creating. Race. CREATE_NEW and handle the exception.
- User names directly as a path. Foreign files are read. normalize and startsWith.
- startsWith with text. Neighbouring folders pass. Compare Path with Path.
- Reading readAllLines for large files. Memory full. lines.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you read a small text file? | Files.readString, encoding |
| Working | What must you do with Files.lines? | Close it |
| Advanced | How do you prevent path traversal? | resolve, normalize, startsWith, links |
| Architect | Folder, database or object storage? | Instances, backup, size |

## LIST Remember
- Path is only an address.
- Files gives reasons when something fails.
- Close lazy streams.
- Try instead of checking first.
- Never trust a name from outside.
- Hide the storage behind an interface.

# Questions

## THEORY MEDIUM
Why must one close the stream from `Files.lines(path)` but not `list.stream()`?
ANSWER: `Files.lines` reads lazily and keeps the file open during this time. If the stream is not closed, the file handle remains occupied until perhaps the garbage collector tidies up. After some thousand calls, "Too many open files" appears. A stream over a list only holds memory. So `Files.lines`, `Files.list`, `Files.walk` and `Files.find` belong in try-with-resources. A final operation such as `count()` does not close the stream by itself.
WHY: On Windows, one notices it sooner: a file that is still open cannot be deleted there. Tests with temporary folders then fail when tidying up.

## MULTIPLE_CHOICE HARD
`Path base = Path.of("/data/photos");` What does `base.resolve("/etc/passwd")` return?
OPTIONS:
( ) `/data/photos/etc/passwd`
( ) An `InvalidPathException`
( ) `/data/etc/passwd`
(*) `/etc/passwd`
ANSWER: If the parameter is an absolute path, `resolve` returns it unchanged. The base folder is dropped.
WHY: So `resolve` alone is no protection for names that come from outside. Only the check `result.normalize().startsWith(base)` ensures that the path remains in the folder. A search for `..` in the text would not have found this case.

## CODE_OUTPUT MEDIUM
What does this program print on Linux or macOS?
```java
import java.nio.file.*;

public class Main {
    public static void main(String[] args) {
        Path p = Path.of("/data/photos/../logs/./app.log");
        System.out.println(p.normalize() + " " + p.getNameCount());
        System.out.println(p.getFileName() + " " + p.normalize().getParent());
        Path base = Path.of("/data/photos");
        System.out.println(Path.of("/data/photos-old/a").startsWith(base) + " "
                + "/data/photos-old/a".startsWith(base.toString()));
        System.out.println(base.resolveSibling("logs") + " " + Files.exists(Path.of("/no/such/file")));
    }
}
```
ANSWER: It prints `/data/logs/app.log 6`, `app.log /data/logs`, `false true` and `/data/logs false`. Without `normalize`, the dots also count as parts. `Path.startsWith` compares whole parts, the comparison of texts only characters.
WHY: The third line shows a real security hole: whoever checks with text permits the neighbouring folder `photos-old`.

## CODING MEDIUM
Write a method that deletes a folder with all its contents. It must not follow symbolic links out of the folder.
ANSWER: `Files.walk` does not follow links by default and lists a folder before its contents. In reverse order, the contents come first, so each folder is empty when its turn comes. For a link, only the link itself is deleted.
WHY: The paths are collected first so that nothing is deleted from under the running stream. An exception from `walk` in the middle would come as an `UncheckedIOException`. For very large trees, `Files.walkFileTree` with a visitor saves the list in memory.
EXAMPLE:
```java
static void deleteTree(Path folder) throws IOException {
    if (Files.notExists(folder, LinkOption.NOFOLLOW_LINKS)) {
        return;
    }
    List<Path> all;
    try (Stream<Path> paths = Files.walk(folder)) {
        all = paths.sorted(Comparator.reverseOrder()).toList();
    }
    for (Path path : all) {
        Files.deleteIfExists(path);
    }
}
```

## SCENARIO HARD
A partner puts files into a folder by SFTP, and your job imports every new file each minute. Now and then, rows at the end are missing, and once a file was imported twice by two instances. How do you make this reliable?
ANSWER: The missing rows: the job reads while the partner is still uploading. The size or age is only a guess. It is better to agree on a sign: the partner uploads under `name.csv.part` and renames at the end, which is atomic in the same folder; or an additional file `name.done` with the number of rows and a checksum. The import checks both. The double import: before reading, an instance takes the file by moving it atomically into the folder `processing`. Only one can succeed, the other gets a `NoSuchFileException` and carries on. In addition, the database remembers the name and checksum of each imported file with a unique constraint, so a repeated delivery does nothing. After success the file goes to `done`, in the case of errors to `failed` with a message. A file that has been lying in `processing` for an hour triggers an alarm, since the instance has probably crashed.
WHY: Files have no transaction. Order arises through atomic renaming and through an import that can be repeated without harm.
