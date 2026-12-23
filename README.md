# MidPoint CodeGen

MidPoint CodeGen is a Java annotation processor that writes the schema and object-building boilerplate of a midPoint/ConnId connector for you. Annotate a model class with `@ConnectorModel`, and at compile time you get a `<ClassName>Builders` class with two static methods: `objectClassInfoBuilder()` for the schema and `connectorObjectBuilder(data)` for the values.

midPoint 4.11 adds midPilot, an AI connector generator, and a low-code framework for REST and SCIM connectors; CodeGen complements them for the connectors that are still written in Java, such as those for SOAP, legacy or otherwise complex APIs.

## Installation

Java 17 or newer. Add `codegen-core` (the annotations) as a dependency and `annotation-processor` to the compiler's processor path. The generated code uses ConnId's `org.identityconnectors.framework.common.objects` classes, which every connector project already has.

```xml
<dependencies>
    <dependency>
        <groupId>dev.kolacek.midpoint.codegen</groupId>
        <artifactId>codegen-core</artifactId>
        <version>1.1.0</version>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <configuration>
                <annotationProcessorPaths>
                    <path>
                        <groupId>dev.kolacek.midpoint.codegen</groupId>
                        <artifactId>annotation-processor</artifactId>
                        <version>1.1.0</version>
                    </path>
                </annotationProcessorPaths>
            </configuration>
        </plugin>
    </plugins>
</build>
```

If you use Lombok, list it before `annotation-processor`. Otherwise its getters don't exist yet when CodeGen looks for them.

## Usage

Annotate the class that holds one object of the target system:

```java
package com.example.connector.model;

@ConnectorModel
public class User {

    @UidField
    private String id;

    @NameField
    private String login;

    @ConnectorAttribute(value = "mail", required = true)
    private String email;

    private boolean enabled;

    private Status status;

    private List<String> groups;

    private ZonedDateTime lastLogin;

    @IgnoreAttribute
    private String passwordHash;

    public Optional<ZonedDateTime> getLastLogin() {
        return Optional.ofNullable(lastLogin);
    }

    // getId(), getLogin(), getEmail(), isEnabled(), getStatus() and getGroups() omitted

    public enum Status {
        ACTIVE,
        LOCKED
    }
}
```

The processor generates `UserBuilders` in the same package (with Maven, under `target/generated-sources/annotations`):

```java
package com.example.connector.model;

import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.Optional;
import org.identityconnectors.framework.common.objects.AttributeInfoBuilder;
import org.identityconnectors.framework.common.objects.ConnectorObjectBuilder;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.identityconnectors.framework.common.objects.ObjectClassInfoBuilder;

public class UserBuilders {
    public static ObjectClassInfoBuilder objectClassInfoBuilder() {
        ObjectClassInfoBuilder builder = new ObjectClassInfoBuilder();
        builder.setType(ObjectClass.ACCOUNT_NAME);
        builder.addAttributeInfo(new AttributeInfoBuilder().setName("id").setRequired(false).setType(String.class).setMultiValued(false).build());
        builder.addAttributeInfo(new AttributeInfoBuilder().setName("login").setRequired(false).setType(String.class).setMultiValued(false).build());
        builder.addAttributeInfo(new AttributeInfoBuilder().setName("mail").setRequired(true).setType(String.class).setMultiValued(false).build());
        builder.addAttributeInfo(new AttributeInfoBuilder().setName("enabled").setRequired(false).setType(boolean.class).setMultiValued(false).build());
        builder.addAttributeInfo(new AttributeInfoBuilder().setName("status").setRequired(false).setType(String.class).setMultiValued(false).build());
        builder.addAttributeInfo(new AttributeInfoBuilder().setName("groups").setRequired(false).setType(String.class).setMultiValued(true).build());
        builder.addAttributeInfo(new AttributeInfoBuilder().setName("lastLogin").setRequired(false).setType(ZonedDateTime.class).setMultiValued(false).build());
        return builder;
    }

    public static ConnectorObjectBuilder connectorObjectBuilder(User data) {
        ConnectorObjectBuilder builder = new ConnectorObjectBuilder();
        builder.setObjectClass(ObjectClass.ACCOUNT);
        if (data == null) {
            return builder;
        }
        builder.setUid(data.getId()).setName(data.getLogin());
        Object idValue = data.getId();
        if (idValue != null) {
            builder.addAttribute("id", idValue);
        }
        Object loginValue = data.getLogin();
        if (loginValue != null) {
            builder.addAttribute("login", loginValue);
        }
        Object emailValue = data.getEmail();
        if (emailValue != null) {
            builder.addAttribute("mail", emailValue);
        }
        builder.addAttribute("enabled", data.isEnabled());
        User.Status statusValue = data.getStatus();
        if (statusValue != null) {
            String statusString = statusValue.name();
            if (statusString != null) {
                builder.addAttribute("status", statusString);
            }
        }
        Collection<?> groupsValue = data.getGroups();
        if (groupsValue != null) {
            builder.addAttribute("groups", groupsValue);
        }
        Optional<ZonedDateTime> lastLoginOptional = data.getLastLogin();
        if (lastLoginOptional != null && lastLoginOptional.isPresent()) {
            builder.addAttribute("lastLogin", lastLoginOptional.get());
        }
        return builder;
    }
}
```

Use it in the connector. Both methods return the builder, so you can add more (operational attributes, for example) before calling `build()`:

```java
@Override
public Schema schema() {
    SchemaBuilder schemaBuilder = new SchemaBuilder(UserConnector.class);
    schemaBuilder.defineObjectClass(UserBuilders.objectClassInfoBuilder().build());
    return schemaBuilder.build();
}

@Override
public void executeQuery(ObjectClass objectClass, Filter query, ResultsHandler handler, OperationOptions options) {
    for (User user : fetchUsers()) { // load from the target system
        if (!handler.handle(UserBuilders.connectorObjectBuilder(user).build())) {
            break;
        }
    }
}
```

The [example connector](example) is a complete project you can build and copy. It also has the hand-written code that CodeGen replaces.

## Reference

### Annotations

All annotations are in `dev.kolacek.midpoint.codegen.annotation`.

**`@ConnectorModel`** (class): generate `<ClassName>Builders` for this class.

| Attribute | Default | Meaning |
|---|---|---|
| `objectClassType` | `__ACCOUNT__` | Object class. `__ACCOUNT__` and `__GROUP__` map to ConnId's `ObjectClass.ACCOUNT` and `GROUP`; any other value becomes `new ObjectClass("<value>")`. `__ALL__` and a blank value are errors. |
| `suffix` | `Builders` | Suffix of the generated class name. |
| `packageName` | package of the class | Package of the generated class. See [Access](#access). |
| `missingGetterPolicy` | `WARNING` | What to do with a field that has no getter. See [Reporting policies](#reporting-policies). |
| `unsupportedTypePolicy` | `WARNING` | What to do with a field of an unsupported type. See [Reporting policies](#reporting-policies). |

Every non-static field declared in the class itself becomes an attribute, unless it has `@IgnoreAttribute`. Inherited fields are left out, and a warning lists them; `@IgnoreAttribute` on an inherited field silences it. The generated code reads each field through its getter, which must be declared in the same class and take no parameters.

**`@ConnectorAttribute`** (field), optional:

| Attribute | Default | Meaning |
|---|---|---|
| `value` | field name | Attribute name. See [Attribute names](#attribute-names). |
| `required` | `false` | Marks the attribute as required in the schema. The generated code doesn't enforce it: a `null` value or an empty `Optional` adds no attribute. |
| `creatable` | `true` | `false` marks the attribute in the schema as not writable on create. |
| `updateable` | `true` | `false` marks the attribute in the schema as not writable on update. |
| `readable` | `true` | `false` marks the attribute in the schema as not readable. It needs `returnedByDefault = false` too, because ConnId rejects the schema otherwise; the processor reports an error. |
| `returnedByDefault` | `true` | `false` marks the attribute in the schema as returned only when it's asked for. |
| `getterName` | JavaBean getter | Getter to read the value with. The default for `email` is `getEmail`, and `isEnabled` for a primitive `boolean enabled`. |

`creatable`, `updateable`, `readable` and `returnedByDefault` only describe the schema, like `required`. `connectorObjectBuilder(data)` still adds the value of such an attribute.

**`@UidField`** and **`@NameField`** (field): the field whose value becomes the object's `Uid` and `Name`. See [Uid and name](#uid-and-name).

**`@EnumAttribute`** (field): `toStringMethod`, default `name`, is the no-argument instance method of the enum that gives the attribute's `String`.

**`@IgnoreAttribute`** (field): leave the field out.

### Attribute names

- Two attributes of a class can't have the same name, also when only upper and lower case differ.
- Only a `String` `@UidField` may be named `__UID__`, and only a `String` `@NameField` may be named `__NAME__`, in exactly that case.
- `__PASSWORD__` and `__CURRENT_PASSWORD__` must be a single `GuardedString`.

The processor reports an error otherwise.

### Types

The return type of the getter decides, not the type of the field:

| Getter type | Attribute |
|---|---|
| `String`, `char`/`Character`, `int`/`Integer`, `long`/`Long`, `float`/`Float`, `double`/`Double`, `boolean`/`Boolean`, `byte`/`Byte`, `BigInteger`, `BigDecimal`, `ZonedDateTime`, `GuardedString`, `GuardedByteArray` | single-valued, same type |
| `byte[]` | single-valued binary `byte[]` |
| enum | single-valued `String`, from the `@EnumAttribute` method |
| `T[]`, or any `Collection<T>` such as `List<T>`, `Set<T>` or `ArrayList<T>`, where `T` is one of the types above but not an enum | multivalued `T` |
| `Optional<T>`, where `T` is a single-valued type above | single-valued `T` |

A `null` value adds no attribute, and neither does an empty `Optional` or an enum whose `@EnumAttribute` method returns `null`. An empty array or collection adds an attribute with no values.

`OptionalInt`, `OptionalLong` and `OptionalDouble` aren't unwrapped and are unsupported, as are `char[]`, type variables, and any type not in the table. An unsupported field is reported according to `unsupportedTypePolicy` and left out of both generated methods.

### Uid and name

- A class must have exactly one `@UidField` and exactly one `@NameField`. They may be on the same field.
- The getter must return a single value: no array (`byte[]` included), `Iterable`, `Optional` or `OptionalInt`/`OptionalLong`/`OptionalDouble`.
- The getter can't return a ConnId `Uid`, `Name` or other `Attribute`, a record, or a type without its own `toString()`. For a record such as `UserId(String value)`, return `id.value()`. To set a `Uid` with a revision, call `setUid` on the builder you get back.
- Both need a getter, whatever `missingGetterPolicy` says.
- A `String` value is passed as it is. Anything else is converted to a `String`: primitives with `String.valueOf`, enums with their `@EnumAttribute` method, other objects with `Objects.toString(value, null)`.
- Both fields are also added as ordinary attributes, like `id` and `login` in the example above. A field of an unsupported type, such as `UUID`, is only the uid or name.

### Reporting policies

`ReportingPolicy` (`dev.kolacek.midpoint.codegen.config`) decides how the processor reports a field it can't generate code for.

| Value | Effect |
|---|---|
| `IGNORE` | Leave the field out without a message. |
| `WARNING` | Leave the field out and report a compiler warning. |
| `ERROR` | Report a compiler error, which fails the build. |

`missingGetterPolicy` (default `WARNING`) covers fields without a getter, and `unsupportedTypePolicy` (default `WARNING`) fields of an unsupported type.

### Access

The generated class calls the model class and the getters of its attributes, uid and name, and uses the enums of enum attributes. None of them, nor any class they're nested in, may be `private`. When `packageName` puts the generated class in another package, they must all be `public`. The processor reports an error otherwise.

## License

This repository is licensed under the [Apache License 2.0](LICENSE).
