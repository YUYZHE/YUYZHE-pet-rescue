package com.yu.petrescue.chat.dto.req;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * App端发送聊天消息请求。
 * <p>
 * 发送人和发送时间由服务端根据登录态与服务器时间生成，前端不能传入。
 */
@Data
public class AppChatMessageSendReq {

    /**
     * 消息类型：text/image/file/video。
     */
    private String contentType;

    /**
     * 文本消息内容。附件消息可作为说明文字。
     */
    @Size(max = 500, message = "消息内容不能超过500字")
    private String content;

    /**
     * 附件对象名（MinIO objectName），附件消息必填。
     */
    @Size(max = 500, message = "附件对象名不能超过500字")
    private String attachmentObjectName;

    /**
     * 附件原始文件名。
     */
    @Size(max = 255, message = "附件名称不能超过255字")
    private String attachmentName;

    /**
     * 附件大小（bytes）。
     */
    private Long attachmentSize;

    /**
     * 附件 MIME 类型。
     */
    @Size(max = 120, message = "附件MIME类型不能超过120字")
    private String attachmentMimeType;
}
