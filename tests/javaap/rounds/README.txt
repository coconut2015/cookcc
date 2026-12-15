Checks that the annotation processor generates each grammar only once when
javac runs more than one round of annotation processing, as it does when
another processor (here ExtraRoundProcessor) generates source files.
