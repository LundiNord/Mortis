public class Main {
    public static void main(String[] args) {
        java.util.Set<Integer> s=new java.util.HashSet<>();
        if(s.add(1)){
            System.out.println("MARK1");
        }
        if(!s.add(1)){
            System.out.println("MARK2");
        }
        if(s.size()==1){
            System.out.println("MARK3");
        }
        for(int x:s){
            System.out.println("MARK4");
        }
    }
}
