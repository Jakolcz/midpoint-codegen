# Example connector

A small read-only midPoint/ConnId connector built with [MidPoint CodeGen](../README.md). Its users and groups are in memory, so it builds and runs without a target system.

## Before and after

Without CodeGen, you write every attribute twice, once for the schema and once for the value. This is part of [`HandWrittenBuilders`](src/test/java/dev/kolacek/midpoint/codegen/example/HandWrittenBuilders.java):

```java
// Schema
builder.addAttributeInfo(new AttributeInfoBuilder("phone", String.class).build());
builder.addAttributeInfo(new AttributeInfoBuilder("type", String.class).build());
builder.addAttributeInfo(new AttributeInfoBuilder("lastLogin", ZonedDateTime.class).setCreateable(false).setUpdateable(false).build());

// Values
if (user.getPhone() != null) {
    builder.addAttribute("phone", user.getPhone());
}
if (user.getType() != null) {
    builder.addAttribute("type", user.getType().name());
}
user.getLastLogin().ifPresent(lastLogin -> builder.addAttribute("lastLogin", lastLogin));
```

With CodeGen, the fields of [`User`](src/main/java/dev/kolacek/midpoint/codegen/example/User.java) are enough:

```java
private final String phone;

private final Type type;

@ConnectorAttribute(creatable = false, updateable = false)
private final ZonedDateTime lastLogin;
```

[`ExampleConnector`](src/main/java/dev/kolacek/midpoint/codegen/example/ExampleConnector.java) then calls the generated code:

```java
schemaBuilder.defineObjectClass(UserBuilders.objectClassInfoBuilder().build());

UserBuilders.connectorObjectBuilder(user).build();
```

[`BuildersTest`](src/test/java/dev/kolacek/midpoint/codegen/example/BuildersTest.java) checks that both ways give the same schema and the same objects.

## Build

You need Java 17 or newer and Maven:

```bash
cd example
mvn verify
```

The generated classes are in `target/generated-sources/annotations`. The build also loads the finished JAR through ConnId, the connector framework of midPoint, and searches it. It doesn't start midPoint.

To see the connector in midPoint, copy `target/example-connector-1.0-SNAPSHOT.jar` to the `icf-connectors` directory in the midPoint home directory and restart midPoint. See [Connector Setup](https://docs.evolveum.com/midpoint/reference/resources/connector-setup/). It was tried in midPoint 4.8.15 and 4.11.1.

## Make it your own

1. Replace `CompanyDirectory` with the client of your target system, and put its address and credentials in `ExampleConfiguration`. Keep at least one configuration property: midPoint fails on a connector without any, and then registers no ConnId connector at all.
2. Replace `User` and `Group` with your own classes.
3. Change the names in `pom.xml` and `Messages.properties`.
4. If your connector needs libraries at runtime, such as an HTTP client or a JDBC driver, package them in `lib/` inside the JAR. Otherwise it fails with a `NoClassDefFoundError`. This plugin does it, and leaves out `provided` dependencies such as ConnId:

   ```xml
   <plugin>
       <groupId>org.apache.maven.plugins</groupId>
       <artifactId>maven-dependency-plugin</artifactId>
       <version>3.8.1</version>
       <executions>
           <execution>
               <phase>prepare-package</phase>
               <goals>
                   <goal>copy-dependencies</goal>
               </goals>
               <configuration>
                   <includeScope>runtime</includeScope>
                   <outputDirectory>${project.build.outputDirectory}/lib</outputDirectory>
               </configuration>
           </execution>
       </executions>
   </plugin>
   ```

CodeGen covers the schema and reading objects. To create, update or delete them, implement ConnId's `CreateOp`, `UpdateOp` and `DeleteOp` yourself.
