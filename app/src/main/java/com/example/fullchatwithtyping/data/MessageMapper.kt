package com.example.fullchatwithtyping.data

// Convert Message -> RealMessageEntity
fun Message.toEntity(): RealMessageEntity {
    return RealMessageEntity(
        _id = this._id ?: "",  // Room requires non-null, fallback to empty string
        senderId = this.senderId,
        receiverId = this.receiverId,
        text = this.text,
        timestamp = this.timestamp
    )
}

// Convert RealMessageEntity -> Message (optional for reading back)
fun RealMessageEntity.toDomain(): Message {
    return Message(
        _id = this._id,
        senderId = this.senderId,
        receiverId = this.receiverId,
        text = this.text,
        timestamp = this.timestamp
    )
}
