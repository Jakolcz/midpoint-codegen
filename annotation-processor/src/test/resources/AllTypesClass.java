/*
 * Copyright 2025 Jakub Koláček
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.kolacek.generator.test;

import dev.kolacek.midpoint.codegen.annotation.ConnectorModel;
import dev.kolacek.midpoint.codegen.annotation.NameField;
import dev.kolacek.midpoint.codegen.annotation.UidField;
import dev.kolacek.midpoint.codegen.config.ReportingPolicy;
import org.identityconnectors.common.security.GuardedByteArray;
import org.identityconnectors.common.security.GuardedString;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

/**
 * One field of every supported type, initialized so that a new instance is populated.
 */
@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.ERROR, missingGetterPolicy = ReportingPolicy.ERROR)
public class AllTypesClass {

    @UidField
    @NameField
    private String id = "id-1";
    private long primitiveLong = 1L;
    private Long boxedLong = 2L;
    private char primitiveChar = 'a';
    private Character boxedChar = 'b';
    private double primitiveDouble = 1.5;
    private Double boxedDouble = 2.5;
    private float primitiveFloat = 3.5f;
    private Float boxedFloat = 4.5f;
    private int primitiveInt = 3;
    private Integer boxedInt = 4;
    private boolean primitiveBoolean = true;
    private Boolean boxedBoolean = false;
    private byte primitiveByte = 5;
    private Byte boxedByte = 6;
    private byte[] bytes = {1, 2, 3};
    private BigDecimal bigDecimal = new BigDecimal("1.25");
    private BigInteger bigInteger = BigInteger.TEN;
    // Left null: creating guarded values needs connector-framework-internal, which isn't on the test classpath
    private GuardedByteArray guardedByteArray;
    private GuardedString guardedString;
    // A null array, which gives an attribute with no values
    private GuardedString[] guardedStrings;
    private ZonedDateTime zonedDateTime = ZonedDateTime.of(2025, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC);
    private Kind kind = Kind.SECOND;
    private String[] stringArray = {"a", "b"};
    private int[] intArray = {1, 2};
    private boolean[] booleanArray = {true, false};
    private Byte[] boxedByteArray = {7, 8};
    private byte[][] byteArrays = {{1}, {2, 3}};
    // The getter returns Integer[], so the generated loop must not unbox into int
    private int[] codes = {5};
    private List<String> stringList = List.of("x", "y");
    private Set<Long> longSet = Set.of(7L);

    public String getId() {
        return id;
    }

    public long getPrimitiveLong() {
        return primitiveLong;
    }

    public Long getBoxedLong() {
        return boxedLong;
    }

    public char getPrimitiveChar() {
        return primitiveChar;
    }

    public Character getBoxedChar() {
        return boxedChar;
    }

    public double getPrimitiveDouble() {
        return primitiveDouble;
    }

    public Double getBoxedDouble() {
        return boxedDouble;
    }

    public float getPrimitiveFloat() {
        return primitiveFloat;
    }

    public Float getBoxedFloat() {
        return boxedFloat;
    }

    public int getPrimitiveInt() {
        return primitiveInt;
    }

    public Integer getBoxedInt() {
        return boxedInt;
    }

    public boolean isPrimitiveBoolean() {
        return primitiveBoolean;
    }

    public Boolean getBoxedBoolean() {
        return boxedBoolean;
    }

    public byte getPrimitiveByte() {
        return primitiveByte;
    }

    public Byte getBoxedByte() {
        return boxedByte;
    }

    public byte[] getBytes() {
        return bytes;
    }

    public BigDecimal getBigDecimal() {
        return bigDecimal;
    }

    public BigInteger getBigInteger() {
        return bigInteger;
    }

    public GuardedByteArray getGuardedByteArray() {
        return guardedByteArray;
    }

    public GuardedString getGuardedString() {
        return guardedString;
    }

    public ZonedDateTime getZonedDateTime() {
        return zonedDateTime;
    }

    public Kind getKind() {
        return kind;
    }

    public String[] getStringArray() {
        return stringArray;
    }

    public int[] getIntArray() {
        return intArray;
    }

    public GuardedString[] getGuardedStrings() {
        return guardedStrings;
    }

    public boolean[] getBooleanArray() {
        return booleanArray;
    }

    public Byte[] getBoxedByteArray() {
        return boxedByteArray;
    }

    public byte[][] getByteArrays() {
        return byteArrays;
    }

    public Integer[] getCodes() {
        return new Integer[]{codes[0], null};
    }

    public List<String> getStringList() {
        return stringList;
    }

    public Set<Long> getLongSet() {
        return longSet;
    }

    public enum Kind {
        FIRST,
        SECOND
    }
}
