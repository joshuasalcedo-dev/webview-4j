# swaswa-core

`swaswa-core` owns the application lifecycle and orchestration API. It depends only on `swaswa-ffi`; applications can
extend `SwaApplication` without including React, shadcn, or the optional component design system.

```xml
<dependency>
    <groupId>io.joshuasalcedo.swaswa</groupId>
    <artifactId>swaswa-core</artifactId>
    <version>${swaswa.version}</version>
</dependency>
```

```java
public final class Notes extends SwaApplication {
    @Override
    protected void build() {
        getMain().add(Html.h1("Notes"));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

The component module provides `DesignSpec`, visual presets, color modes, and `SwaDesignApplication` for apps that want
the shadcn-backed theme system. Core itself only supplies the lifecycle hook `beforeBuild()` for optional application
layers to prepare their root before the UI is built.
