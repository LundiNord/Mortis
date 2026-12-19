public class Main {
    public static void main(String[] args) {
        java.util.Map<String,Integer> m=new java.util.HashMap<>();
        if(m.isEmpty()){
            System.out.println("MARK1");
        }
        m.put("k",1);
        if(!m.isEmpty()){
            System.out.println("MARK2");
        }
        for(String k:m.keySet()){
            System.out.println("MARK3");
        }
        m.merge("k",1,Integer::sum);
        if(m.get("k")==2){
            System.out.println("MARK4");
        }
    }
}
