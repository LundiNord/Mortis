public class Main {
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>(java.util.List.of(3,1));
        java.util.Collections.sort(l);
        if(l.get(0)==1){
            System.out.println("MARK1");
        }
    }
}
