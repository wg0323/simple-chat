package com.simplechat.server.chat.converter;

import com.simplechat.common.util.BeanUtils;
import com.simplechat.server.chat.entity.Message;
import com.simplechat.server.chat.vo.MessageVO;

/**
 * 消息对象转换。
 */
public final class MessageConverter {

    private MessageConverter() {
    }

    public static MessageVO toVO(Message message) {
        return BeanUtils.toBean(message, MessageVO.class);
    }
}
