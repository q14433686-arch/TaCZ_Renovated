package com.mojang.serialization; import java.util.Optional;
public class DataResult<T> { public T getOrThrow(){throw new UnsupportedOperationException("serialization not modeled");} public Optional<T> result(){return Optional.empty();} }
