public class Main {
    public static void main(String[] args) {
        java.util.Map<String,java.util.List<Integer>> m=new java.util.HashMap<>();
        java.util.List<Integer> l=new java.util.ArrayList<>();
        m.put("a",l);
        m.get("a").add(3);
        m.computeIfAbsent("a",k->new java.util.ArrayList<>()).add(4);
        if(l.size()==2){
            System.out.println("MARK1");
        }
    }
}
