export interface DashboardMetrics {
  totalAnimals: number;
  publishedAnimals: number;
  pendingAdoptions: number;
  monthApprovedAdoptions: number;
  activeChats: number;
  pendingChats: number;
  pendingCheckins: number;
  pendingVolunteerApplications: number;
  activeVolunteers: number;
  activeEvents: number;
  pendingEventParticipants: number;
  adoptionRate: number;
}

export interface DashboardTrend {
  date: string;
  adoptions: number;
  newAnimals: number;
}

export interface DashboardSummary {
  metrics: DashboardMetrics;
  todoList: TodoItem[];
  adoptionTrend: DashboardTrend[];
  animalStatusDistribution: DistributionItem[];
  adoptionFunnel: DistributionItem[];
  recentAdoptions: RecentItem[];
  recentChats: RecentItem[];
  recentCheckins: RecentItem[];
}

export interface RecentItem {
  id: number;
  title: string;
  subtitle: string;
  statusText: string;
  time: string | null;
  routePath: string;
}

export interface TodoItem {
  key: string;
  title: string;
  description: string;
  count: number;
  routePath: string;
  level: string;
}

export interface DistributionItem {
  code: number;
  label: string;
  value: number;
}
