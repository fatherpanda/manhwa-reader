package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.dto.BookTagCountDTO;
import com.fnthero.manhwa.models.BookTag;
import java.util.List;
import java.util.Map;

public interface BookTagRepositoriesCustom {
    public List<Map<String, String>> listGroupValue();

    public List<BookTag> listByArrayBookCode(List<String> bookCodeList);

    public List<Long> findByTagValueAndTagNameGroup(String tagValue, String tagName);

    public boolean updateName(BookTag bookTag, String tagName);

    public List<BookTagCountDTO> listByTagCount();
}
