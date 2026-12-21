package com.emm.mygame.backend.content.infrastructure.json;

sealed interface Reading permits KnownWord, UnknownForm, UnnamedHomograph, ImpossibleHomograph {}
