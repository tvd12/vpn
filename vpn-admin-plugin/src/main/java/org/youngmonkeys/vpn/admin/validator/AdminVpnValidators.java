/*
 * Copyright 2026 youngmonkeys.org
 * 
 * Licensed under the ezyplatform, Version 1.0.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *     https://youngmonkeys.org/licenses/ezyplatform-1.0.0.txt
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
*/

package org.youngmonkeys.vpn.admin.validator;

import com.tvd12.ezyhttp.core.exception.HttpBadRequestException;
import org.youngmonkeys.ezyplatform.constant.CommonContentType;

import javax.servlet.http.Part;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.ezyplatform.util.Strings.toBigDecimalOrNull;

public final class AdminVpnValidators {

    private AdminVpnValidators() {}

    public static <E extends Enum<E>> boolean isEnumValue(
        Class<E> enumType,
        String value
    ) {
        if (isBlank(value)) {
            return false;
        }
        for (E it : enumType.getEnumConstants()) {
            if (it.name().equals(value)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidContentType(String value) {
        return isBlank(value)
            || isEnumValue(CommonContentType.class, value.trim());
    }

    public static BigDecimal toNonNegativeDecimalOrNull(String value) {
        if (isBlank(value)) {
            return null;
        }
        BigDecimal answer = toBigDecimalOrNull(value.trim());
        return answer != null && answer.signum() >= 0 ? answer : null;
    }

    public static boolean isInvalidDate(long value) {
        return value < 0;
    }

    public static boolean isOverLength(String value, int maxLength) {
        return value != null && value.trim().length() > maxLength;
    }

    public static Map<String, String> singleError(String field, String error) {
        Map<String, String> errors = new HashMap<>();
        errors.put(field, error);
        return errors;
    }

    public static void throwIfHasErrors(Map<String, String> errors) {
        if (!errors.isEmpty()) {
            throw new HttpBadRequestException(errors);
        }
    }

    public static void validateFilePart(Part filePart, long maxSize) {
        if (filePart == null
            || filePart.getSize() <= 0
            || filePart.getSize() > maxSize
        ) {
            throwIfHasErrors(singleError("file", "invalid"));
        }
    }

    public static void validateFilePart(
        Part filePart,
        long maxSize,
        List<String> extensions
    ) {
        validateFilePart(filePart, maxSize);
        if (!extensions.contains(getFileExtension(filePart.getSubmittedFileName()))) {
            throwIfHasErrors(singleError("file", "invalidType"));
        }
    }

    private static String getFileExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int index = fileName.lastIndexOf('.');
        return index < 0 ? "" : fileName.substring(index + 1).toLowerCase(Locale.ENGLISH);
    }
}
