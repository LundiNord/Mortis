public class Main {
    public static void main(String[] args) {
        java.util.Map<String,Integer> m=new java.util.HashMap<>();
        m.put("a",1);
        if(m.containsKey("a")){
            System.out.println("MARK1");
        }
        if(m.get("b")==null){
            System.out.println("MARK2");
        }
        if(m.size()==1){
            System.out.println("MARK3");
        }
    }
}
