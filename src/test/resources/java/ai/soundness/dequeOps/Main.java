public class Main {
    public static void main(String[] args) {
        java.util.Deque<Integer> s=new java.util.ArrayDeque<>();
        s.addFirst(1);
        s.addLast(2);
        if(s.getFirst()==1){
            System.out.println("MARK1");
        }
        if(s.size()==2){
            System.out.println("MARK2");
        }
    }
}
