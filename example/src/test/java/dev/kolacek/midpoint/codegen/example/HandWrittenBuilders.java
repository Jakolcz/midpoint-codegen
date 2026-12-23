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

package dev.kolacek.midpoint.codegen.example;

import org.identityconnectors.framework.common.objects.AttributeInfoBuilder;
import org.identityconnectors.framework.common.objects.ConnectorObjectBuilder;
import org.identityconnectors.framework.common.objects.Name;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.identityconnectors.framework.common.objects.ObjectClassInfoBuilder;
import org.identityconnectors.framework.common.objects.OperationalAttributes;
import org.identityconnectors.framework.common.objects.Uid;

import java.time.ZonedDateTime;

/**
 * The code you write yourself without CodeGen. {@link BuildersTest} checks that the generated code does the same.
 */
final class HandWrittenBuilders {
    private HandWrittenBuilders() {
    }

    static ObjectClassInfoBuilder userInfo() {
        ObjectClassInfoBuilder builder = new ObjectClassInfoBuilder();
        builder.setType(ObjectClass.ACCOUNT_NAME);
        builder.addAttributeInfo(new AttributeInfoBuilder(Uid.NAME, String.class).setCreateable(false).setUpdateable(false).build());
        builder.addAttributeInfo(new AttributeInfoBuilder(Name.NAME, String.class).setRequired(true).build());
        builder.addAttributeInfo(new AttributeInfoBuilder("mail", String.class).setRequired(true).build());
        builder.addAttributeInfo(new AttributeInfoBuilder("phone", String.class).build());
        builder.addAttributeInfo(new AttributeInfoBuilder(OperationalAttributes.ENABLE_NAME, boolean.class).build());
        builder.addAttributeInfo(new AttributeInfoBuilder("type", String.class).build());
        builder.addAttributeInfo(new AttributeInfoBuilder("groups", String.class).setMultiValued(true).build());
        builder.addAttributeInfo(new AttributeInfoBuilder("lastLogin", ZonedDateTime.class).setCreateable(false).setUpdateable(false).build());
        return builder;
    }

    static ConnectorObjectBuilder userObject(User user) {
        ConnectorObjectBuilder builder = new ConnectorObjectBuilder();
        builder.setObjectClass(ObjectClass.ACCOUNT);
        builder.setUid(user.getId());
        builder.setName(user.getLogin());
        builder.addAttribute("mail", user.getEmail());
        if (user.getPhone() != null) {
            builder.addAttribute("phone", user.getPhone());
        }
        builder.addAttribute(OperationalAttributes.ENABLE_NAME, user.isEnabled());
        if (user.getType() != null) {
            builder.addAttribute("type", user.getType().name());
        }
        if (user.getGroups() != null) {
            builder.addAttribute("groups", user.getGroups());
        }
        user.getLastLogin().ifPresent(lastLogin -> builder.addAttribute("lastLogin", lastLogin));
        return builder;
    }

    static ObjectClassInfoBuilder groupInfo() {
        ObjectClassInfoBuilder builder = new ObjectClassInfoBuilder();
        builder.setType(ObjectClass.GROUP_NAME);
        builder.addAttributeInfo(new AttributeInfoBuilder(Uid.NAME, String.class).setCreateable(false).setUpdateable(false).build());
        builder.addAttributeInfo(new AttributeInfoBuilder(Name.NAME, String.class).setRequired(true).build());
        builder.addAttributeInfo(new AttributeInfoBuilder("description", String.class).build());
        return builder;
    }

    static ConnectorObjectBuilder groupObject(Group group) {
        ConnectorObjectBuilder builder = new ConnectorObjectBuilder();
        builder.setObjectClass(ObjectClass.GROUP);
        builder.setUid(group.getId());
        builder.setName(group.getName());
        if (group.getDescription() != null) {
            builder.addAttribute("description", group.getDescription());
        }
        return builder;
    }
}
