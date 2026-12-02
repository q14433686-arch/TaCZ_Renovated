package net.minecraft.network.codec; public interface StreamCodec<B,T> { static <B,T> StreamCodec<B,T> unit(T value){return new StreamCodec<>(){};} }
