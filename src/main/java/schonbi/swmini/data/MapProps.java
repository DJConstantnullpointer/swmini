package schonbi.swmini.data;

public enum MapProps {
    WIDTH("width"),
    HEIGHT("height"),
    EDGES("edges"),
    SOURCE("source"),
    DEST("dest"),
    COLOR("color"),
    X("x"),
    Y("y")
    ;

    public final String prop;

    MapProps(String prop){
        this.prop = prop;
    }
}
