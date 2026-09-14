package net.minecraft.src;

import java.util.*;

/** Skip unrelated scenarios; each selected range still advances through real world ticks. */
public final class IC2HMProofSelection {
    private final Set<String> groups=new TreeSet<String>();
    public IC2HMProofSelection() {
        String requested=System.getenv("IC2HM_PROOF_SUITES");
        Set<String> known=new TreeSet<String>(Arrays.asList("formation","process","fluids","visual","buildcraft","legacy"));
        if(requested==null || requested.equals("all")) groups.addAll(known);
        else groups.addAll(Arrays.asList(requested.split(",")));
        if(groups.isEmpty() || !known.containsAll(groups)) throw new IllegalArgumentException("Unknown proof suites: "+groups);
        if(groups.contains("visual") && groups.contains("fluids")) groups.add("process");
        if(!Boolean.parseBoolean(System.getenv("IC2HM_PROOF_BUILDCRAFT"))) groups.remove("buildcraft");
    }
    public boolean has(String group) { return groups.contains(group); }
    public String names() { return groups.toString(); }
    public int next(int tick) {
        if(tick==0 && !has("process") && !has("visual")) {
            if(has("fluids")) return 270;
            return afterProcess();
        }
        if(tick==45 && !has("process")) return 590;
        if(tick==270) return afterProcess();
        if(tick==570) return has("visual")?590:afterVisual();
        if(tick==675) return afterVisual();
        if(tick==910) return -1;
        return tick+1;
    }
    private int afterProcess() {
        if(has("buildcraft")) return 290;
        return has("visual")?590:afterVisual();
    }
    private int afterVisual() { return has("legacy")?700:-1; }
}
