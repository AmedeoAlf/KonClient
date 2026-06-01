package io.github.amedeoalf.konclient

import kotlin.enums.enumEntries

enum class Action(val code: Byte) {
    SUCCESS(0),
    ERROR(1),
    END_SESSION(2),
    SESSION_INIT(3),
    LOAD_START(4),
    PROGRESS(5),
    LOAD_END(6),
    SIGN_IN(7),
    SIGN_UP(8),
    CHECK_PASSWORD(9),
    SET_PASSWORD(10),
    REMOVE_ACCOUNT(11),
    ADD_CONTACT(12),
    REMOVE_CONTACT(13),
    SET_BLOCK(14),
    SET_NICKNAME(15),
    ADD_GROUP(16),
    GET_CONTACTS(17),
    GET_CHATS(18),
    SEND_MESSAGE(19),
    CLEAR_CHAT(20),
    DELETE_USER(21),
    RESET_KEY(22);

    companion object {
        fun fromByte(byte: Byte): Action? =
            enumEntries<Action>().binarySearch { it.code - byte }.let {
                if (it == -1) null
                else enumEntries<Action>()[it]
            }
    }
}