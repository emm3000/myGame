package com.emm.mygame.backend.content.infrastructure.json.frames;

sealed interface Reading permits KnownWord, UnknownForm, UnnamedHomograph, ImpossibleHomograph {}
