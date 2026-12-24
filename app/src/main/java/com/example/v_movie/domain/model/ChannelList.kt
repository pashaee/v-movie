package com.example.v_movie.domain.model

data class ChannelList(
    val channels: List<Channel>,
    val fromCache: Boolean,
)
